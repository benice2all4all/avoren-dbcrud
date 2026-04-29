package com.avoren.crud.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.avoren.crud.ActionGuardRequest;
import com.avoren.crud.ActionGuardResult;
import com.avoren.crud.CrudMutationGuardRequest;
import com.avoren.crud.CrudMutationGuardResult;
import com.avoren.crud.CrudMutationType;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.security.AuthorizationService;

@Service
public class RuntimeMutationGuardService {

    private final MetadataCatalogService metadataCatalogService;
    private final AuthorizationService authorizationService;

    public RuntimeMutationGuardService(MetadataCatalogService metadataCatalogService, AuthorizationService authorizationService) {
        this.metadataCatalogService = metadataCatalogService;
        this.authorizationService = authorizationService;
    }

    public CrudMutationGuardResult evaluateMutation(
        String editorId,
        CrudMutationType mutationType,
        CrudMutationGuardRequest request,
        Authentication authentication
    ) {
        EditorDefinition editor = requireEditor(editorId, authentication);
        return evaluateMutation(editor, mutationType, request, authentication);
    }

    public CrudMutationGuardResult evaluateMutation(
        EditorDefinition editor,
        CrudMutationType mutationType,
        CrudMutationGuardRequest request,
        Authentication authentication
    ) {
        authorizationService.requireEditorAccess(authentication, editor);
        int targetCount = normalizeTargetCount(request == null ? null : request.targetCount());
        boolean confirmationProvided = request != null && request.confirmationProvided();
        boolean approvalGranted = request != null && request.approvalGranted();
        String reason = request == null ? null : request.reason();

        List<String> blockingReasons = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        boolean mutationEnabled = isMutationEnabled(editor, mutationType);
        if (!mutationEnabled) {
            blockingReasons.add(disabledMessage(editor, mutationType));
        }

        boolean approvalRequired = isApprovalRequired(mutationType, targetCount);
        boolean confirmationRequired = requiresConfirmation(mutationType, targetCount);
        boolean reasonRequired = requiresReason(mutationType, targetCount);

        if (approvalRequired) {
            warnings.add(approvalWarning(mutationType, targetCount));
            if (!approvalGranted) {
                blockingReasons.add("Approval is required before executing this mutation.");
            }
        }
        if (confirmationRequired && !confirmationProvided) {
            blockingReasons.add("Explicit confirmation is required for this mutation.");
        }
        if (reasonRequired && (reason == null || reason.isBlank())) {
            blockingReasons.add("A non-empty change reason is required for this mutation.");
        }

        return new CrudMutationGuardResult(
            editor.id(),
            mutationType,
            targetCount,
            mutationEnabled,
            confirmationRequired,
            reasonRequired,
            approvalRequired,
            blockingReasons.isEmpty(),
            List.copyOf(blockingReasons),
            List.copyOf(warnings)
        );
    }

    public ActionGuardResult evaluateAction(
        String editorId,
        String actionId,
        ActionGuardRequest request,
        Authentication authentication
    ) {
        EditorDefinition editor = requireEditor(editorId, authentication);
        ActionDefinition action = editor.actions() == null ? null : editor.actions().stream()
            .filter(candidate -> candidate.id().equals(actionId))
            .findFirst()
            .orElse(null);
        if (action == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Action not found: " + actionId);
        }

        authorizationService.requireActionAccess(authentication, editor, action);

        int targetCount = normalizeTargetCount(request == null ? null : request.targetCount());
        boolean confirmationProvided = request != null && request.confirmationProvided();
        boolean approvalGranted = request != null && request.approvalGranted();
        String reason = request == null ? null : request.reason();

        List<String> blockingReasons = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        boolean approvalRequired = actionRequiresApproval(action, targetCount);
        boolean confirmationRequired = action.requiresConfirmation() || action.actionType() == ActionType.DELETE || action.actionType() == ActionType.BULK_UPDATE;
        boolean reasonRequired = action.requiresReason() || action.actionType() == ActionType.DELETE || action.actionType() == ActionType.BULK_UPDATE;

        if (approvalRequired) {
            warnings.add("This action follows an approval-oriented safety flow before execution.");
            if (!approvalGranted) {
                blockingReasons.add("Approval is required before executing this action.");
            }
        }
        if (confirmationRequired && !confirmationProvided) {
            blockingReasons.add("Explicit confirmation is required for this action.");
        }
        if (reasonRequired && (reason == null || reason.isBlank())) {
            blockingReasons.add("A non-empty change reason is required for this action.");
        }

        return new ActionGuardResult(
            editor.id(),
            action.id(),
            action.actionType().name(),
            targetCount,
            true,
            confirmationRequired,
            reasonRequired,
            approvalRequired,
            blockingReasons.isEmpty(),
            List.copyOf(blockingReasons),
            List.copyOf(warnings)
        );
    }

    private EditorDefinition requireEditor(String editorId, Authentication authentication) {
        EditorDefinition editor = metadataCatalogService.findEditor(editorId);
        if (editor == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Editor not found: " + editorId);
        }
        authorizationService.requireEditorAccess(authentication, editor);
        return editor;
    }

    private boolean isMutationEnabled(EditorDefinition editor, CrudMutationType mutationType) {
        return switch (mutationType) {
            case CREATE -> editor.allowCreate();
            case UPDATE -> editor.allowUpdate();
            case DELETE -> editor.allowDelete();
            case BULK_UPDATE -> editor.allowBulkUpdate();
        };
    }

    private boolean isApprovalRequired(CrudMutationType mutationType, int targetCount) {
        return switch (mutationType) {
            case DELETE, BULK_UPDATE -> true;
            case UPDATE -> targetCount > 1;
            case CREATE -> false;
        };
    }

    private boolean requiresConfirmation(CrudMutationType mutationType, int targetCount) {
        return mutationType == CrudMutationType.DELETE
            || mutationType == CrudMutationType.BULK_UPDATE
            || (mutationType == CrudMutationType.UPDATE && targetCount > 1);
    }

    private boolean requiresReason(CrudMutationType mutationType, int targetCount) {
        return mutationType == CrudMutationType.DELETE
            || mutationType == CrudMutationType.BULK_UPDATE
            || (mutationType == CrudMutationType.UPDATE && targetCount > 1);
    }

    private boolean actionRequiresApproval(ActionDefinition action, int targetCount) {
        return switch (action.actionType()) {
            case DELETE, BULK_UPDATE, APPROVE -> true;
            case EXECUTE -> targetCount > 1;
            default -> false;
        };
    }

    private String disabledMessage(EditorDefinition editor, CrudMutationType mutationType) {
        return "Editor " + editor.id() + " does not allow " + mutationType.name().toLowerCase().replace('_', ' ') + " operations.";
    }

    private String approvalWarning(CrudMutationType mutationType, int targetCount) {
        return switch (mutationType) {
            case DELETE -> "Delete operations are always routed through an approval-oriented safety gate.";
            case BULK_UPDATE -> "Bulk updates are treated as dangerous mutations and require approval before execution.";
            case UPDATE -> "Multi-record updates require approval before execution. Target count: " + targetCount + ".";
            case CREATE -> "No approval gate is currently required for create operations.";
        };
    }

    private int normalizeTargetCount(Integer targetCount) {
        if (targetCount == null || targetCount < 1) {
            return 1;
        }
        return targetCount;
    }
}
