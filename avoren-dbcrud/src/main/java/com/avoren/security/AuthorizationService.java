package com.avoren.security;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.service.MetadataCatalogService;

@Service("authorizationService")
public class AuthorizationService {

    private final PlatformRoleResolver platformRoleResolver;
    private final MetadataCatalogService metadataCatalogService;

    public AuthorizationService(PlatformRoleResolver platformRoleResolver, MetadataCatalogService metadataCatalogService) {
        this.platformRoleResolver = platformRoleResolver;
        this.metadataCatalogService = metadataCatalogService;
    }

    public boolean canAccessAdminApi(Authentication authentication) {
        Set<String> roles = platformRoleResolver.resolveRoles(authentication);
        return roles.contains("admin") || roles.contains("platform-admin");
    }

    public boolean canAccessConnectionsAdmin(Authentication authentication) {
        if (canAccessAdminApi(authentication)) {
            return true;
        }
        Set<String> roles = platformRoleResolver.resolveRoles(authentication);
        return roles.contains("connection_manager");
    }

    public boolean canManageConnections(Authentication authentication) {
        return canAccessConnectionsAdmin(authentication);
    }

    public boolean canUseConnection(Authentication authentication, com.avoren.metadata.ConnectionReference connectionReference) {
        if (connectionReference == null) {
            return false;
        }
        if (canManageConnections(authentication)) {
            return true;
        }
        List<String> allowedRoles = connectionReference.allowedRoles();
        if (allowedRoles == null || allowedRoles.isEmpty()) {
            return true;
        }
        Set<String> roles = platformRoleResolver.resolveRoles(authentication);
        return allowedRoles.stream()
            .map(this::normalizeRole)
            .anyMatch(roles::contains);
    }

    public boolean canAccessEditor(Authentication authentication, EditorDefinition definition) {
        return hasAccess(authentication, definition == null ? null : definition.allowedRoles());
    }

    public boolean canAccessProfile(Authentication authentication, EditorProfile profile) {
        if (profile == null) {
            return false;
        }
        return canAccessEditor(authentication, metadataCatalogService.findEditor(profile.editorId()));
    }

    public boolean canManageGenerator(Authentication authentication, GeneratorDefinition definition) {
        return hasAccess(authentication, definition == null ? null : definition.allowedRoles());
    }

    public boolean canExecuteAction(Authentication authentication, EditorDefinition editorDefinition, ActionDefinition actionDefinition) {
        if (editorDefinition == null || actionDefinition == null) {
            return false;
        }
        if (!canAccessEditor(authentication, editorDefinition)) {
            return false;
        }
        if (canAccessAdminApi(authentication)) {
            return true;
        }

        List<String> actionRoles = actionDefinition.allowedRoles();
        if (actionRoles == null || actionRoles.isEmpty()) {
            return true;
        }

        Set<String> roles = platformRoleResolver.resolveRoles(authentication);
        return actionRoles.stream()
            .map(this::normalizeRole)
            .anyMatch(roles::contains);
    }

    public void requireEditorAccess(Authentication authentication, EditorDefinition definition) {
        if (!canAccessEditor(authentication, definition)) {
            throw new AccessDeniedException("Access denied for editor " + (definition == null ? "unknown" : definition.id()));
        }
    }

    public void requireProfileAccess(Authentication authentication, EditorProfile profile) {
        if (!canAccessProfile(authentication, profile)) {
            throw new AccessDeniedException("Access denied for profile " + (profile == null ? "unknown" : profile.id()));
        }
    }

    public void requireGeneratorAccess(Authentication authentication, GeneratorDefinition definition) {
        if (!canManageGenerator(authentication, definition)) {
            throw new AccessDeniedException("Access denied for generator " + (definition == null ? "unknown" : definition.id()));
        }
    }

    public void requireActionAccess(Authentication authentication, EditorDefinition editorDefinition, ActionDefinition actionDefinition) {
        if (!canExecuteAction(authentication, editorDefinition, actionDefinition)) {
            throw new AccessDeniedException(
                "Access denied for action " + (actionDefinition == null ? "unknown" : actionDefinition.id())
                    + " on editor " + (editorDefinition == null ? "unknown" : editorDefinition.id())
            );
        }
    }

    private boolean hasAccess(Authentication authentication, List<String> allowedRoles) {
        if (canAccessAdminApi(authentication)) {
            return true;
        }
        if (allowedRoles == null || allowedRoles.isEmpty()) {
            return true;
        }

        Set<String> roles = platformRoleResolver.resolveRoles(authentication);
        return allowedRoles.stream()
            .map(this::normalizeRole)
            .anyMatch(roles::contains);
    }

    private String normalizeRole(String role) {
        return role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
    }
}
