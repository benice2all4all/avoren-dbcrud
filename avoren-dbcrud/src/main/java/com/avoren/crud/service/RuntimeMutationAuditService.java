package com.avoren.crud.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.avoren.connectors.ConnectorExecutionResult;
import com.avoren.crud.CrudMutationExecutionResult;
import com.avoren.crud.CrudMutationType;
import com.avoren.crud.RuntimeMutationAuditEntryView;
import com.avoren.crud.RuntimeMutationAuditQuery;
import com.avoren.persistence.entity.RuntimeMutationAuditEntity;
import com.avoren.persistence.repository.RuntimeMutationAuditRepository;

@Service
public class RuntimeMutationAuditService {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() { };
    private static final TypeReference<List<String>> LIST_TYPE = new TypeReference<>() { };

    private final RuntimeMutationAuditRepository runtimeMutationAuditRepository;
    private final ObjectMapper objectMapper;

    public RuntimeMutationAuditService(
        ObjectProvider<RuntimeMutationAuditRepository> runtimeMutationAuditRepositoryProvider,
        ObjectMapper objectMapper
    ) {
        this.runtimeMutationAuditRepository = runtimeMutationAuditRepositoryProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    public void record(
        CrudMutationExecutionResult result,
        ConnectorExecutionResult connectorResult,
        String transactionPolicy
    ) {
        if (runtimeMutationAuditRepository == null || result == null) {
            return;
        }

        RuntimeMutationAuditEntity entity = new RuntimeMutationAuditEntity();
        entity.setCreatedAt(Instant.now());
        entity.setEditorId(result.editorId());
        entity.setMutationType(result.mutationType().name());
        entity.setExecuted(result.executed());
        entity.setSimulated(result.simulated());
        entity.setTargetCount(result.targetCount());
        entity.setObjectName(result.objectName());
        entity.setConnectorType(connectorResult == null ? null : connectorResult.connectorType());
        entity.setTransactionPolicy(transactionPolicy);
        entity.setSqlPreview(result.sqlPreview());
        entity.setValuesJson(toJson(result.values()));
        entity.setMatchCriteriaJson(toJson(result.matchCriteria()));
        entity.setWarningsJson(toJson(result.warnings()));
        entity.setAuditMessage(result.auditMessage());
        runtimeMutationAuditRepository.save(entity);
    }

    public List<RuntimeMutationAuditEntity> entries() {
        if (runtimeMutationAuditRepository == null) {
            return List.of();
        }
        return runtimeMutationAuditRepository.findAll();
    }

    public List<RuntimeMutationAuditEntryView> query(RuntimeMutationAuditQuery query) {
        if (runtimeMutationAuditRepository == null) {
            return List.of();
        }
        RuntimeMutationAuditQuery safeQuery = normalize(query);
        return runtimeMutationAuditRepository.findAll().stream()
            .filter(entry -> matches(entry, safeQuery))
            .sorted(Comparator.comparing(RuntimeMutationAuditEntity::getCreatedAt).reversed()
                .thenComparing(RuntimeMutationAuditEntity::getId, Comparator.reverseOrder()))
            .limit(safeQuery.limit())
            .map(this::toView)
            .toList();
    }

    public RuntimeMutationAuditEntryView requireEntry(Long auditId) {
        if (runtimeMutationAuditRepository == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Runtime mutation audit storage is not configured.");
        }
        RuntimeMutationAuditEntity entity = runtimeMutationAuditRepository.findById(auditId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Audit entry not found: " + auditId));
        return toView(entity);
    }

    private RuntimeMutationAuditQuery normalize(RuntimeMutationAuditQuery query) {
        if (query == null) {
            return new RuntimeMutationAuditQuery(null, null, null, null, 50);
        }
        int limit = query.limit() < 1 ? 50 : Math.min(query.limit(), 200);
        return new RuntimeMutationAuditQuery(query.editorId(), query.mutationType(), query.executed(), query.simulated(), limit);
    }

    private boolean matches(RuntimeMutationAuditEntity entry, RuntimeMutationAuditQuery query) {
        if (query.editorId() != null && !query.editorId().isBlank() && !query.editorId().equals(entry.getEditorId())) {
            return false;
        }
        if (query.mutationType() != null && !query.mutationType().name().equals(entry.getMutationType())) {
            return false;
        }
        if (query.executed() != null && query.executed().booleanValue() != entry.isExecuted()) {
            return false;
        }
        if (query.simulated() != null && query.simulated().booleanValue() != entry.isSimulated()) {
            return false;
        }
        return true;
    }

    private RuntimeMutationAuditEntryView toView(RuntimeMutationAuditEntity entity) {
        return new RuntimeMutationAuditEntryView(
            entity.getId(),
            entity.getCreatedAt(),
            entity.getEditorId(),
            CrudMutationType.valueOf(entity.getMutationType()),
            entity.isExecuted(),
            entity.isSimulated(),
            entity.getTargetCount(),
            entity.getObjectName(),
            entity.getConnectorType(),
            entity.getTransactionPolicy(),
            entity.getSqlPreview(),
            fromJson(entity.getValuesJson(), MAP_TYPE, Map.of()),
            fromJson(entity.getMatchCriteriaJson(), MAP_TYPE, Map.of()),
            fromJson(entity.getWarningsJson(), LIST_TYPE, List.of()),
            entity.getAuditMessage()
        );
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Map.of() : value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize runtime mutation audit payload", exception);
        }
    }

    private <T> T fromJson(String value, TypeReference<T> type, T fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return objectMapper.readValue(value, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize runtime mutation audit payload", exception);
        }
    }
}
