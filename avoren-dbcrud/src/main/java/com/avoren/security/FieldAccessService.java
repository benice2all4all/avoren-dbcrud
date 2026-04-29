package com.avoren.security;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.FieldDefinition;

@Service
public class FieldAccessService {

    private final AuthorizationService authorizationService;
    private final PlatformRoleResolver platformRoleResolver;

    public FieldAccessService(AuthorizationService authorizationService, PlatformRoleResolver platformRoleResolver) {
        this.authorizationService = authorizationService;
        this.platformRoleResolver = platformRoleResolver;
    }

    public EditorDefinition filterEditorFields(EditorDefinition editor, Authentication authentication) {
        if (editor == null) {
            return null;
        }
        List<FieldDefinition> visibleFields = safeFields(editor.fields()).stream()
            .filter(field -> canViewField(authentication, editor, field))
            .toList();
        return new EditorDefinition(
            editor.id(),
            editor.name(),
            editor.systemId(),
            editor.baseObject(),
            editor.objectType(),
            editor.primaryKeyFields(),
            editor.defaultSortFields(),
            editor.defaultFilters(),
            editor.allowCreate(),
            editor.allowUpdate(),
            editor.allowDelete(),
            editor.allowBulkUpdate(),
            editor.auditPolicy(),
            editor.transactionPolicy(),
            visibleFields,
            editor.relationships(),
            editor.actions(),
            editor.allowedRoles()
        );
    }

    public boolean canViewField(Authentication authentication, EditorDefinition editor, FieldDefinition field) {
        if (field == null) {
            return false;
        }
        if (authorizationService.canAccessAdminApi(authentication)) {
            return true;
        }
        if (editor != null && !authorizationService.canAccessEditor(authentication, editor)) {
            return false;
        }
        List<String> roles = field.visibleToRoles();
        if (roles == null || roles.isEmpty()) {
            return true;
        }
        return hasAnyRole(authentication, roles);
    }

    public boolean canEditField(Authentication authentication, List<String> scopedRoles) {
        if (authorizationService.canAccessAdminApi(authentication)) {
            return true;
        }
        if (scopedRoles == null || scopedRoles.isEmpty()) {
            return false;
        }
        return hasAnyRole(authentication, scopedRoles);
    }

    public boolean canWriteField(Authentication authentication, EditorDefinition editor, FieldDefinition field) {
        if (field == null) {
            return false;
        }
        if (authorizationService.canAccessAdminApi(authentication)) {
            return true;
        }
        if (editor != null && !authorizationService.canAccessEditor(authentication, editor)) {
            return false;
        }
        return field.editable() || canEditField(authentication, field.editableByRoles());
    }

    public Map<String, Object> filterReadablePayload(
        Authentication authentication,
        EditorDefinition editor,
        Map<String, Object> payload,
        Map<String, FieldDefinition> fieldsByName
    ) {
        if (payload == null || payload.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> filtered = new LinkedHashMap<>();
        payload.forEach((fieldName, value) -> {
            FieldDefinition field = fieldsByName.get(fieldName);
            if (field != null && canViewField(authentication, editor, field)) {
                filtered.put(fieldName, value);
            }
        });
        return Collections.unmodifiableMap(new LinkedHashMap<>(filtered));
    }

    private boolean hasAnyRole(Authentication authentication, List<String> candidateRoles) {
        Set<String> roles = platformRoleResolver.resolveRoles(authentication);
        return candidateRoles.stream()
            .filter(Objects::nonNull)
            .map(role -> role.trim().toLowerCase(Locale.ROOT))
            .anyMatch(roles::contains);
    }

    private List<FieldDefinition> safeFields(List<FieldDefinition> fields) {
        return fields == null ? List.of() : fields;
    }
}
