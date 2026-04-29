package com.avoren.crud.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.avoren.connectors.ConnectorCountPlan;
import com.avoren.connectors.ConnectorExecutionOptions;
import com.avoren.connectors.ConnectorExecutionResult;
import com.avoren.connectors.ConnectorExecutionService;
import com.avoren.connectors.ConnectorMutationPlan;
import com.avoren.connectors.ConnectorMutationPlanner;
import com.avoren.connectors.ConnectorReadbackPlan;
import com.avoren.crud.CrudExecutionMetadata;
import com.avoren.crud.CrudMutationExecuteRequest;
import com.avoren.crud.CrudMutationExecutionResult;
import com.avoren.crud.CrudMutationGuardResult;
import com.avoren.crud.CrudMutationType;
import com.avoren.crud.CrudReadbackInfo;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.SystemDefinition;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.security.AuthorizationService;
import com.avoren.security.FieldAccessService;

@Service
public class RuntimeCrudExecutionService {

    private static final int MAX_BULK_UPDATE_TARGETS = 500;
    private static final int READBACK_SAMPLE_LIMIT = 25;

    private final MetadataCatalogService metadataCatalogService;
    private final AuthorizationService authorizationService;
    private final FieldAccessService fieldAccessService;
    private final RuntimeMutationGuardService runtimeMutationGuardService;
    private final ConnectorMutationPlanner connectorMutationPlanner;
    private final ConnectorExecutionService connectorExecutionService;
    private final RuntimeMutationAuditService runtimeMutationAuditService;

    public RuntimeCrudExecutionService(
        MetadataCatalogService metadataCatalogService,
        AuthorizationService authorizationService,
        FieldAccessService fieldAccessService,
        RuntimeMutationGuardService runtimeMutationGuardService,
        ConnectorMutationPlanner connectorMutationPlanner,
        ConnectorExecutionService connectorExecutionService,
        RuntimeMutationAuditService runtimeMutationAuditService
    ) {
        this.metadataCatalogService = metadataCatalogService;
        this.authorizationService = authorizationService;
        this.fieldAccessService = fieldAccessService;
        this.runtimeMutationGuardService = runtimeMutationGuardService;
        this.connectorMutationPlanner = connectorMutationPlanner;
        this.connectorExecutionService = connectorExecutionService;
        this.runtimeMutationAuditService = runtimeMutationAuditService;
    }

    public CrudMutationExecutionResult execute(
        String editorId,
        CrudMutationType mutationType,
        CrudMutationExecuteRequest request,
        Authentication authentication
    ) {
        EditorDefinition editor = requireEditor(editorId, authentication);
        CrudMutationExecuteRequest safeRequest = request == null
            ? new CrudMutationExecuteRequest(null, false, false, null, Map.of(), Map.of())
            : request;

        CrudMutationGuardResult guardResult = runtimeMutationGuardService.evaluateMutation(
            editorId,
            mutationType,
            safeRequest.toGuardRequest(),
            authentication
        );
        if (!guardResult.executable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, String.join(" ", guardResult.blockingReasons()));
        }

        Map<String, FieldDefinition> fieldsByName = fieldsByName(editor.fields());
        Map<String, Object> values = normalizePayload(safeRequest.values());
        Map<String, Object> matchCriteria = normalizePayload(safeRequest.matchCriteria());

        validateMutationShape(editor, mutationType, guardResult.targetCount(), values, matchCriteria, fieldsByName, authentication);

        ConnectorMutationPlan plan = connectorMutationPlanner.plan(
            editor,
            mutationType,
            values,
            matchCriteria,
            guardResult.targetCount()
        );

        SystemDefinition system = metadataCatalogService.findSystem(editor.systemId());
        ConnectionReference connection = system == null ? null : metadataCatalogService.findConnection(system.connectionRefId());
        Integer verifiedMatchCount = verifyBulkExecutionTargetCount(mutationType, editor, matchCriteria, guardResult.targetCount(), system, connection);

        String transactionPolicy = normalizeTransactionPolicy(editor.transactionPolicy());
        boolean transactionRequested = requiresTransactionalExecution(transactionPolicy);
        boolean connectorSupportsTransactions = connectorExecutionService.supportsTransactions(system);
        ConnectorExecutionOptions executionOptions = new ConnectorExecutionOptions(
            transactionRequested && connectorSupportsTransactions,
            transactionPolicy
        );
        ConnectorExecutionResult connectorResult = connectorExecutionService.execute(system, connection, plan, executionOptions).orElse(null);

        boolean executed = connectorResult != null && connectorResult.executed();
        boolean simulated = !executed;
        int requestedTargetCount = guardResult.targetCount();
        int affectedRowCount = executed ? connectorResult.affectedRows() : 0;
        int resultTargetCount = executed ? affectedRowCount : requestedTargetCount;

        Map<String, Object> readableValues = fieldAccessService.filterReadablePayload(authentication, editor, values, fieldsByName);
        Map<String, Object> previewValues = buildSqlPreviewValues(authentication, editor, values, fieldsByName);
        Map<String, Object> readableMatchCriteria = fieldAccessService.filterReadablePayload(authentication, editor, matchCriteria, fieldsByName);
        ReadbackBundle readbackBundle = buildReadbackBundle(
            editor,
            mutationType,
            authentication,
            values,
            matchCriteria,
            system,
            connection,
            connectorResult,
            verifiedMatchCount
        );

        CrudMutationExecutionResult result = new CrudMutationExecutionResult(
            editor.id(),
            mutationType,
            true,
            executed,
            simulated,
            resultTargetCount,
            editor.baseObject(),
            buildSqlPreview(editor, mutationType, previewValues, readableMatchCriteria),
            readableValues,
            readableMatchCriteria,
            new CrudExecutionMetadata(
                requestedTargetCount,
                affectedRowCount,
                executed ? "EXECUTED" : "SIMULATED",
                verifiedMatchCount
            ),
            readbackBundle.rows(),
            readbackBundle.info(),
            buildAuditMessage(editor, mutationType, requestedTargetCount, resultTargetCount, executed, safeRequest.reason()),
            mergeWarnings(
                guardResult.warnings(),
                mutationType,
                system,
                connection,
                connectorResult,
                transactionPolicy,
                transactionRequested,
                connectorSupportsTransactions,
                requestedTargetCount,
                resultTargetCount,
                readbackBundle,
                verifiedMatchCount
            )
        );
        runtimeMutationAuditService.record(result, connectorResult, transactionPolicy);
        return result;
    }

    private EditorDefinition requireEditor(String editorId, Authentication authentication) {
        EditorDefinition editor = metadataCatalogService.findEditor(editorId);
        if (editor == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Editor not found: " + editorId);
        }
        authorizationService.requireEditorAccess(authentication, editor);
        return editor;
    }

    private void validateMutationShape(
        EditorDefinition editor,
        CrudMutationType mutationType,
        int targetCount,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        Map<String, FieldDefinition> fieldsByName,
        Authentication authentication
    ) {
        validateKnownFields(values, fieldsByName, "values");
        validateKnownFields(matchCriteria, fieldsByName, "matchCriteria");
        validateCriteriaFields(editor, matchCriteria, fieldsByName, authentication, "matchCriteria");

        switch (mutationType) {
            case CREATE -> validateCreate(editor, values, fieldsByName, authentication);
            case UPDATE -> validateUpdate(editor, targetCount, values, matchCriteria, fieldsByName, authentication);
            case DELETE -> validateDelete(editor, matchCriteria);
            case BULK_UPDATE -> validateBulkUpdate(editor, targetCount, values, matchCriteria, fieldsByName, authentication);
        }
    }

    private void validateCreate(
        EditorDefinition editor,
        Map<String, Object> values,
        Map<String, FieldDefinition> fieldsByName,
        Authentication authentication
    ) {
        if (values.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Create mutations require a non-empty values payload.");
        }

        for (FieldDefinition field : fieldsByName.values()) {
            if (field.required() && !values.containsKey(field.name())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing required field for create: " + field.name());
            }
        }

        for (String fieldName : values.keySet()) {
            FieldDefinition field = fieldsByName.get(fieldName);
            if (!canWriteOnCreate(editor, field, authentication)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field is not writable during create: " + fieldName);
            }
        }
    }

    private void validateUpdate(
        EditorDefinition editor,
        int targetCount,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        Map<String, FieldDefinition> fieldsByName,
        Authentication authentication
    ) {
        if (targetCount > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Multi-record updates must use the bulk-update mutation endpoint.");
        }
        requirePrimaryKeys(editor, matchCriteria, "Single-record updates require primary-key match criteria.");
        requireNonEmptyValues(values, "Update mutations require at least one field in values.");
        forbidPrimaryKeyMutation(editor, values);

        for (String fieldName : values.keySet()) {
            FieldDefinition field = fieldsByName.get(fieldName);
            if (!canWriteOnUpdate(editor, field, authentication)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field is not writable during update: " + fieldName);
            }
        }
    }

    private void validateDelete(EditorDefinition editor, Map<String, Object> matchCriteria) {
        requirePrimaryKeys(editor, matchCriteria, "Delete mutations require primary-key match criteria.");
    }

    private void validateBulkUpdate(
        EditorDefinition editor,
        int targetCount,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        Map<String, FieldDefinition> fieldsByName,
        Authentication authentication
    ) {
        if (targetCount < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bulk updates require targetCount >= 2.");
        }
        if (targetCount > MAX_BULK_UPDATE_TARGETS) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Bulk updates currently support at most " + MAX_BULK_UPDATE_TARGETS + " target rows per request."
            );
        }
        requireNonEmptyValues(values, "Bulk updates require at least one field in values.");
        if (matchCriteria.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bulk updates require non-empty match criteria.");
        }
        forbidPrimaryKeyMutation(editor, values);

        for (String fieldName : values.keySet()) {
            FieldDefinition field = fieldsByName.get(fieldName);
            if (!canWriteOnUpdate(editor, field, authentication)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field is not writable during bulk update: " + fieldName);
            }
        }
    }

    private Integer verifyBulkExecutionTargetCount(
        CrudMutationType mutationType,
        EditorDefinition editor,
        Map<String, Object> matchCriteria,
        int requestedTargetCount,
        SystemDefinition system,
        ConnectionReference connection
    ) {
        if (mutationType != CrudMutationType.BULK_UPDATE || system == null || connection == null) {
            return null;
        }
        Integer verifiedMatchCount = connectorExecutionService.countMatchingRows(
                system,
                connection,
                new ConnectorCountPlan(editor.baseObject(), matchCriteria)
            )
            .orElse(null);
        if (verifiedMatchCount == null) {
            return null;
        }
        if (verifiedMatchCount < 2) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bulk update verification found fewer than two matching rows.");
        }
        if (verifiedMatchCount != requestedTargetCount) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Bulk update verification count " + verifiedMatchCount + " does not match requested targetCount " + requestedTargetCount + "."
            );
        }
        return verifiedMatchCount;
    }

    private void validateKnownFields(Map<String, Object> payload, Map<String, FieldDefinition> fieldsByName, String label) {
        for (String fieldName : payload.keySet()) {
            if (!fieldsByName.containsKey(fieldName)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown field in " + label + ": " + fieldName);
            }
        }
    }

    private void validateCriteriaFields(
        EditorDefinition editor,
        Map<String, Object> payload,
        Map<String, FieldDefinition> fieldsByName,
        Authentication authentication,
        String label
    ) {
        for (String fieldName : payload.keySet()) {
            FieldDefinition field = fieldsByName.get(fieldName);
            if (field != null && !fieldAccessService.canViewField(authentication, editor, field)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field is not accessible in " + label + ": " + fieldName);
            }
        }
    }

    private void requireNonEmptyValues(Map<String, Object> values, String message) {
        if (values.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private void requirePrimaryKeys(EditorDefinition editor, Map<String, Object> matchCriteria, String message) {
        List<String> primaryKeys = editor.primaryKeyFields() == null ? List.of() : editor.primaryKeyFields();
        if (primaryKeys.isEmpty() || primaryKeys.stream().anyMatch(key -> !matchCriteria.containsKey(key))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private void forbidPrimaryKeyMutation(EditorDefinition editor, Map<String, Object> values) {
        Set<String> keys = new LinkedHashSet<>(editor.primaryKeyFields() == null ? List.of() : editor.primaryKeyFields());
        List<String> illegal = values.keySet().stream()
            .filter(keys::contains)
            .sorted()
            .toList();
        if (!illegal.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Primary key fields cannot be mutated: " + String.join(", ", illegal));
        }
    }

    private boolean canWriteOnCreate(EditorDefinition editor, FieldDefinition field, Authentication authentication) {
        return field.editable() || containsIgnoreCase(editor.primaryKeyFields(), field.name()) || hasScopedWriteRole(field, authentication);
    }

    private boolean canWriteOnUpdate(EditorDefinition editor, FieldDefinition field, Authentication authentication) {
        return fieldAccessService.canWriteField(authentication, editor, field);
    }

    private boolean hasScopedWriteRole(FieldDefinition field, Authentication authentication) {
        return fieldAccessService.canEditField(authentication, field.editableByRoles());
    }

    private Map<String, FieldDefinition> fieldsByName(List<FieldDefinition> fields) {
        if (fields == null || fields.isEmpty()) {
            return Map.of();
        }
        Map<String, FieldDefinition> mapped = new LinkedHashMap<>();
        for (FieldDefinition field : fields) {
            mapped.put(field.name(), field);
        }
        return Map.copyOf(mapped);
    }

    private Map<String, Object> normalizePayload(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> normalized = new LinkedHashMap<>();
        payload.forEach(normalized::put);
        return normalized;
    }

    private Map<String, Object> buildSqlPreviewValues(
        Authentication authentication,
        EditorDefinition editor,
        Map<String, Object> values,
        Map<String, FieldDefinition> fieldsByName
    ) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> previewValues = new LinkedHashMap<>();
        values.forEach((fieldName, value) -> {
            FieldDefinition field = fieldsByName.get(fieldName);
            if (field != null && !fieldAccessService.canViewField(authentication, editor, field)) {
                previewValues.put(fieldName, "[REDACTED]");
            } else {
                previewValues.put(fieldName, value);
            }
        });
        return Map.copyOf(previewValues);
    }

    private String buildSqlPreview(
        EditorDefinition editor,
        CrudMutationType mutationType,
        Map<String, Object> values,
        Map<String, Object> matchCriteria
    ) {
        List<Map.Entry<String, Object>> orderedValues = orderedEntries(editor, values);
        return switch (mutationType) {
            case CREATE -> "insert into " + editor.baseObject()
                + " (" + orderedValues.stream().map(Map.Entry::getKey).collect(Collectors.joining(", ")) + ") values ("
                + orderedValues.stream().map(Map.Entry::getValue).map(this::renderSqlValue).collect(Collectors.joining(", ")) + ")";
            case UPDATE, BULK_UPDATE -> "update " + editor.baseObject()
                + " set " + orderedValues.stream()
                    .map(entry -> entry.getKey() + " = " + renderSqlValue(entry.getValue()))
                    .collect(Collectors.joining(", "))
                + " where " + renderCriteria(matchCriteria);
            case DELETE -> "delete from " + editor.baseObject() + " where " + renderCriteria(matchCriteria);
        };
    }

    private String renderCriteria(Map<String, Object> matchCriteria) {
        return matchCriteria.entrySet().stream()
            .map(entry -> entry.getKey() + " = " + renderSqlValue(entry.getValue()))
            .collect(Collectors.joining(" and "));
    }

    private List<Map.Entry<String, Object>> orderedEntries(EditorDefinition editor, Map<String, Object> values) {
        List<Map.Entry<String, Object>> ordered = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        if (editor.fields() != null) {
            for (FieldDefinition field : editor.fields()) {
                if (values.containsKey(field.name())) {
                    ordered.add(Map.entry(field.name(), values.get(field.name())));
                    seen.add(field.name());
                }
            }
        }
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (!seen.contains(entry.getKey())) {
                ordered.add(Map.entry(entry.getKey(), entry.getValue()));
            }
        }
        return List.copyOf(ordered);
    }

    private String renderSqlValue(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return "'" + String.valueOf(value).replace("'", "''") + "'";
    }

    private String buildAuditMessage(
        EditorDefinition editor,
        CrudMutationType mutationType,
        int requestedTargetCount,
        int resultTargetCount,
        boolean executed,
        String reason
    ) {
        AuditPolicy auditPolicy = editor.auditPolicy();
        String base = mutationType.name() + " " + editor.baseObject()
            + " (requestedTargetCount=" + requestedTargetCount
            + ", resultTargetCount=" + resultTargetCount
            + ", executed=" + executed + ")";
        if (auditPolicy == null || !auditPolicy.enabled()) {
            return base + " | audit disabled";
        }

        List<String> parts = new ArrayList<>();
        parts.add(base);
        parts.add("audit enabled");
        parts.add("captureBefore=" + auditPolicy.captureBeforeValues());
        parts.add("captureAfter=" + auditPolicy.captureAfterValues());
        if (reason != null && !reason.isBlank()) {
            parts.add("reason=" + reason);
        }
        return String.join(" | ", parts);
    }

    private ReadbackBundle buildReadbackBundle(
        EditorDefinition editor,
        CrudMutationType mutationType,
        Authentication authentication,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        SystemDefinition system,
        ConnectionReference connection,
        ConnectorExecutionResult connectorResult,
        Integer verifiedMatchCount
    ) {
        if (connectorResult == null || !connectorResult.executed()) {
            return new ReadbackBundle(List.of(), new CrudReadbackInfo(false, 0, null, false, "NONE", "Mutation was not executed."));
        }
        if (editor.auditPolicy() == null || !editor.auditPolicy().captureAfterValues()) {
            return new ReadbackBundle(List.of(), new CrudReadbackInfo(false, 0, null, false, "NONE", "Audit policy does not capture after values."));
        }
        if (mutationType == CrudMutationType.DELETE) {
            return new ReadbackBundle(List.of(), new CrudReadbackInfo(false, 0, null, false, "NONE", "Delete mutations do not support readback."));
        }
        if (mutationType == CrudMutationType.BULK_UPDATE) {
            return buildBulkUpdateReadbackBundle(editor, authentication, values, matchCriteria, system, connection, verifiedMatchCount);
        }

        Map<String, Object> readbackCriteria = resolveReadbackCriteria(editor, mutationType, values, matchCriteria);
        if (readbackCriteria.isEmpty()) {
            return new ReadbackBundle(List.of(), new CrudReadbackInfo(false, 0, 1, false, "PRIMARY_KEY", "Primary-key criteria were not available for readback."));
        }

        List<String> visibleColumns = editor.fields() == null ? List.of() : editor.fields().stream()
            .filter(field -> fieldAccessService.canViewField(authentication, editor, field))
            .map(FieldDefinition::name)
            .toList();
        if (visibleColumns.isEmpty()) {
            return new ReadbackBundle(List.of(), new CrudReadbackInfo(false, 0, 1, false, "PRIMARY_KEY", "No readable fields are available for readback."));
        }

        List<Map<String, Object>> rows = connectorExecutionService.readback(
                system,
                connection,
                new ConnectorReadbackPlan(editor.baseObject(), visibleColumns, readbackCriteria, resolveReadbackOrderColumns(editor, visibleColumns), 1)
            )
            .orElse(List.of());
        return new ReadbackBundle(rows, new CrudReadbackInfo(true, rows.size(), 1, false, "PRIMARY_KEY", null));
    }

    private ReadbackBundle buildBulkUpdateReadbackBundle(
        EditorDefinition editor,
        Authentication authentication,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        SystemDefinition system,
        ConnectionReference connection,
        Integer verifiedMatchCount
    ) {
        Map<String, Object> readbackCriteria = resolveBulkUpdateReadbackCriteria(matchCriteria, values);
        if (readbackCriteria.isEmpty()) {
            return new ReadbackBundle(
                List.of(),
                new CrudReadbackInfo(false, 0, READBACK_SAMPLE_LIMIT, true, "POST_MUTATION_SAMPLE", "Bulk update readback criteria were empty after mutation values were applied.")
            );
        }

        List<String> visibleColumns = editor.fields() == null ? List.of() : editor.fields().stream()
            .filter(field -> fieldAccessService.canViewField(authentication, editor, field))
            .map(FieldDefinition::name)
            .toList();
        if (visibleColumns.isEmpty()) {
            return new ReadbackBundle(List.of(), new CrudReadbackInfo(false, 0, READBACK_SAMPLE_LIMIT, true, "POST_MUTATION_SAMPLE", "No readable fields are available for readback."));
        }

        List<Map<String, Object>> rows = connectorExecutionService.readback(
                system,
                connection,
                new ConnectorReadbackPlan(
                    editor.baseObject(),
                    visibleColumns,
                    readbackCriteria,
                    resolveReadbackOrderColumns(editor, visibleColumns),
                    READBACK_SAMPLE_LIMIT
                )
            )
            .orElse(List.of());
        int expectedMatches = verifiedMatchCount == null ? rows.size() : verifiedMatchCount;
        boolean limited = expectedMatches > rows.size() && rows.size() >= READBACK_SAMPLE_LIMIT;
        return new ReadbackBundle(rows, new CrudReadbackInfo(true, rows.size(), READBACK_SAMPLE_LIMIT, limited, "POST_MUTATION_SAMPLE", null));
    }

    private List<String> resolveReadbackOrderColumns(EditorDefinition editor, List<String> visibleColumns) {
        List<String> primaryKeys = editor.primaryKeyFields() == null ? List.of() : editor.primaryKeyFields();
        List<String> orderedPrimaryKeys = primaryKeys.stream()
            .filter(visibleColumns::contains)
            .distinct()
            .toList();
        if (!orderedPrimaryKeys.isEmpty()) {
            return orderedPrimaryKeys;
        }
        return visibleColumns.stream().limit(3).toList();
    }

    private Map<String, Object> resolveBulkUpdateReadbackCriteria(
        Map<String, Object> matchCriteria,
        Map<String, Object> values
    ) {
        Map<String, Object> criteria = new LinkedHashMap<>();
        if (matchCriteria != null) {
            criteria.putAll(matchCriteria);
        }
        if (values != null) {
            values.forEach(criteria::put);
        }
        return criteria;
    }

    private Map<String, Object> resolveReadbackCriteria(
        EditorDefinition editor,
        CrudMutationType mutationType,
        Map<String, Object> values,
        Map<String, Object> matchCriteria
    ) {
        List<String> primaryKeys = editor.primaryKeyFields() == null ? List.of() : editor.primaryKeyFields();
        if (primaryKeys.isEmpty()) {
            return Map.of();
        }

        Map<String, Object> criteria = new LinkedHashMap<>();
        for (String primaryKey : primaryKeys) {
            Object value = mutationType == CrudMutationType.CREATE ? values.get(primaryKey) : matchCriteria.get(primaryKey);
            if (value == null) {
                return Map.of();
            }
            criteria.put(primaryKey, value);
        }
        return criteria;
    }

    private List<String> mergeWarnings(
        List<String> guardWarnings,
        CrudMutationType mutationType,
        SystemDefinition system,
        ConnectionReference connection,
        ConnectorExecutionResult connectorResult,
        String transactionPolicy,
        boolean transactionRequested,
        boolean connectorSupportsTransactions,
        int requestedTargetCount,
        int resultTargetCount,
        ReadbackBundle readbackBundle,
        Integer verifiedMatchCount
    ) {
        List<String> warnings = new ArrayList<>();
        if (guardWarnings != null) {
            warnings.addAll(guardWarnings);
        }
        if (verifiedMatchCount != null) {
            warnings.add("Bulk update match criteria were verified against " + verifiedMatchCount + " row(s) before execution.");
        }
        if (connectorResult != null && connectorResult.executed()) {
            warnings.add("Mutation executed through connector: " + connectorResult.connectorType());
            warnings.add("Connector affected " + resultTargetCount + " row(s). Requested target count: " + requestedTargetCount + ".");
            if (requestedTargetCount != resultTargetCount) {
                warnings.add("Affected row count differs from requested target count.");
            }
            if (transactionRequested && connectorSupportsTransactions) {
                warnings.add("Transaction policy applied during connector execution: " + transactionPolicy);
            } else if (transactionRequested) {
                warnings.add("Transaction policy requested but connector does not support transactions: " + transactionPolicy);
            } else {
                warnings.add("Transaction policy resolved to non-transactional connector execution: " + transactionPolicy);
            }
            if (readbackBundle.info().attempted()) {
                warnings.add("Readback captured " + readbackBundle.rows().size() + " row(s) after execution.");
            } else if (readbackBundle.info().skippedReason() != null) {
                warnings.add("Readback skipped: " + readbackBundle.info().skippedReason());
            }
        } else if (system == null) {
            warnings.add("Execution remains simulated because the editor system metadata is not registered.");
        } else if (connection == null) {
            warnings.add("Execution remains simulated because no connection metadata is registered for system: " + system.id());
        } else {
            warnings.add("Execution remains simulated because connector execution was unavailable for system type: " + system.type());
        }
        return List.copyOf(warnings);
    }

    private String normalizeTransactionPolicy(String transactionPolicy) {
        if (transactionPolicy == null || transactionPolicy.isBlank()) {
            return "NONE";
        }
        return transactionPolicy.trim().replace('-', '_').toUpperCase(Locale.ROOT);
    }

    private boolean requiresTransactionalExecution(String transactionPolicy) {
        return switch (normalizeTransactionPolicy(transactionPolicy)) {
            case "NONE", "OFF", "DISABLED", "AUTOCOMMIT" -> false;
            default -> true;
        };
    }

    private boolean containsIgnoreCase(List<String> values, String candidate) {
        if (values == null || candidate == null) {
            return false;
        }
        return values.stream().filter(Objects::nonNull).anyMatch(value -> value.equalsIgnoreCase(candidate));
    }

    private record ReadbackBundle(List<Map<String, Object>> rows, CrudReadbackInfo info) {
    }
}
