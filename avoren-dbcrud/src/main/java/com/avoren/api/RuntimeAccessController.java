package com.avoren.api;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.avoren.crud.CrudMutationGuardResult;
import com.avoren.crud.CrudMutationType;
import com.avoren.crud.RuntimeMutationAuditEntryView;
import com.avoren.crud.RuntimeMutationAuditQuery;
import com.avoren.crud.service.RuntimeMutationAuditService;
import com.avoren.crud.service.RuntimeMutationGuardService;
import com.avoren.generator.service.GeneratorService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.GeneratorExecutionPlan;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.security.AuthorizationService;
import com.avoren.security.FieldAccessService;

@RestController
@RequestMapping("/api/runtime")
public class RuntimeAccessController {

    private final MetadataCatalogService metadataCatalogService;
    private final GeneratorService generatorService;
    private final AuthorizationService authorizationService;
    private final FieldAccessService fieldAccessService;
    private final RuntimeMutationAuditService runtimeMutationAuditService;
    private final RuntimeMutationGuardService runtimeMutationGuardService;

    public RuntimeAccessController(
        MetadataCatalogService metadataCatalogService,
        GeneratorService generatorService,
        AuthorizationService authorizationService,
        FieldAccessService fieldAccessService,
        RuntimeMutationAuditService runtimeMutationAuditService,
        RuntimeMutationGuardService runtimeMutationGuardService
    ) {
        this.metadataCatalogService = metadataCatalogService;
        this.generatorService = generatorService;
        this.authorizationService = authorizationService;
        this.fieldAccessService = fieldAccessService;
        this.runtimeMutationAuditService = runtimeMutationAuditService;
        this.runtimeMutationGuardService = runtimeMutationGuardService;
    }

    @GetMapping("/editors/{editorId}")
    public EditorDefinition editor(@PathVariable String editorId, Authentication authentication) {
        EditorDefinition editor = requireEditor(editorId, authentication);
        return fieldAccessService.filterEditorFields(editor, authentication);
    }

    @PostMapping("/preview/editor")
    @ResponseStatus(HttpStatus.OK)
    public EditorDefinition previewEditor(@RequestBody EditorDefinition editor, Authentication authentication) {
        authorizationService.requireEditorAccess(authentication, editor);
        return fieldAccessService.filterEditorFields(editor, authentication);
    }

    @GetMapping("/editors/{editorId}/actions")
    public List<ActionDefinition> actions(@PathVariable String editorId, Authentication authentication) {
        EditorDefinition editor = requireEditor(editorId, authentication);
        List<ActionDefinition> actions = editor.actions() == null ? List.of() : editor.actions();
        return actions.stream()
            .filter(action -> authorizationService.canExecuteAction(authentication, editor, action))
            .toList();
    }

    @PostMapping("/preview/editor/actions")
    @ResponseStatus(HttpStatus.OK)
    public List<ActionDefinition> previewActions(@RequestBody EditorDefinition editor, Authentication authentication) {
        authorizationService.requireEditorAccess(authentication, editor);
        List<ActionDefinition> actions = editor.actions() == null ? List.of() : editor.actions();
        return actions.stream()
            .filter(action -> authorizationService.canExecuteAction(authentication, editor, action))
            .toList();
    }

    @GetMapping("/editors/{editorId}/actions/{actionId}")
    public ActionDefinition action(
        @PathVariable String editorId,
        @PathVariable String actionId,
        Authentication authentication
    ) {
        EditorDefinition editor = requireEditor(editorId, authentication);
        List<ActionDefinition> actions = editor.actions() == null ? List.of() : editor.actions();
        ActionDefinition action = actions.stream()
            .filter(candidate -> candidate.id().equals(actionId))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Action not found: " + actionId));
        authorizationService.requireActionAccess(authentication, editor, action);
        return action;
    }

    @PostMapping("/preview/mutations/{mutationType}/guard")
    @ResponseStatus(HttpStatus.OK)
    public CrudMutationGuardResult previewMutationGuard(
        @PathVariable String mutationType,
        @RequestBody RuntimePreviewRequest request,
        Authentication authentication
    ) {
        if (request == null || request.editor() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Editor preview payload is required.");
        }
        return runtimeMutationGuardService.evaluateMutation(
            request.editor(),
            CrudMutationType.fromToken(mutationType),
            request.guardRequest(),
            authentication
        );
    }

    @GetMapping("/editors/{editorId}/history")
    public List<RuntimeMutationAuditEntryView> editorHistory(
        @PathVariable String editorId,
        @RequestParam(required = false) String mutationType,
        @RequestParam(required = false) Boolean executed,
        @RequestParam(required = false) Boolean simulated,
        @RequestParam(defaultValue = "50") int limit,
        Authentication authentication
    ) {
        requireEditor(editorId, authentication);
        CrudMutationType parsedMutationType = mutationType == null || mutationType.isBlank()
            ? null
            : CrudMutationType.fromToken(mutationType);
        return runtimeMutationAuditService.query(new RuntimeMutationAuditQuery(editorId, parsedMutationType, executed, simulated, limit));
    }

    @GetMapping("/audit/{auditId}")
    public RuntimeMutationAuditEntryView auditEntry(@PathVariable Long auditId, Authentication authentication) {
        RuntimeMutationAuditEntryView entry = runtimeMutationAuditService.requireEntry(auditId);
        requireEditor(entry.editorId(), authentication);
        return entry;
    }

    @GetMapping("/profiles/{profileId}")
    public EditorProfile profile(@PathVariable String profileId, Authentication authentication) {
        EditorProfile profile = metadataCatalogService.findProfile(profileId);
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found: " + profileId);
        }
        authorizationService.requireProfileAccess(authentication, profile);
        return profile;
    }

    @PostMapping("/preview/profile")
    @ResponseStatus(HttpStatus.OK)
    public EditorProfile previewProfile(@RequestBody RuntimePreviewRequest request, Authentication authentication) {
        if (request == null || request.profile() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile preview payload is required.");
        }
        EditorProfile profile = request.profile();
        EditorDefinition linkedEditor = resolvePreviewEditor(request, profile);
        authorizationService.requireEditorAccess(authentication, linkedEditor);
        return profile;
    }

    @GetMapping("/generators/{generatorId}")
    public GeneratorDefinition generator(@PathVariable String generatorId, Authentication authentication) {
        GeneratorDefinition generator = generatorService.findGenerator(generatorId);
        if (generator == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Generator not found: " + generatorId);
        }
        authorizationService.requireGeneratorAccess(authentication, generator);
        return generator;
    }

    @PostMapping("/generators/{generatorId}/plan")
    @ResponseStatus(HttpStatus.OK)
    public GeneratorExecutionPlan plan(
        @PathVariable String generatorId,
        @RequestBody Map<String, String> inputs,
        Authentication authentication
    ) {
        GeneratorExecutionPlan plan = generatorService.plan(generatorId, inputs, authentication);
        if (plan == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Generator not found: " + generatorId);
        }
        return plan;
    }

    private EditorDefinition requireEditor(String editorId, Authentication authentication) {
        EditorDefinition editor = metadataCatalogService.findEditor(editorId);
        if (editor == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Editor not found: " + editorId);
        }
        authorizationService.requireEditorAccess(authentication, editor);
        return editor;
    }

    private EditorDefinition resolvePreviewEditor(RuntimePreviewRequest request, EditorProfile profile) {
        if (request.editor() != null && profile.editorId() != null && profile.editorId().equals(request.editor().id())) {
            return request.editor();
        }
        EditorDefinition persistedEditor = metadataCatalogService.findEditor(profile.editorId());
        if (persistedEditor == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Editor not found for profile preview: " + profile.editorId());
        }
        return persistedEditor;
    }
}
