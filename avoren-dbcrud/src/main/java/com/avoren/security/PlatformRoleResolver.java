package com.avoren.security;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import com.avoren.identity.service.IdentityAdminService;
import com.avoren.metadata.AdGroupRoleMapping;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.RoleDefinition;
import com.avoren.metadata.service.MetadataCatalogService;

@Component
public class PlatformRoleResolver {

    private final IdentityAdminService identityAdminService;
    private final MetadataCatalogService metadataCatalogService;

    public PlatformRoleResolver(IdentityAdminService identityAdminService, MetadataCatalogService metadataCatalogService) {
        this.identityAdminService = identityAdminService;
        this.metadataCatalogService = metadataCatalogService;
    }

    public Set<String> resolveRoles(Authentication authentication) {
        if (authentication == null) {
            return Set.of();
        }

        Set<String> resolved = new LinkedHashSet<>();
        authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .map(this::normalizeAuthority)
            .forEach(resolved::add);

        DirectoryUser directoryUser = identityAdminService.findByUsername(authentication.getName());
        if (directoryUser == null || !directoryUser.enabled()) {
            return Set.copyOf(resolved);
        }

        List<String> adGroups = safeList(directoryUser.adGroups());
        safeList(directoryUser.localRoles()).stream()
            .map(this::normalizeRole)
            .forEach(resolved::add);

        identityAdminService.mappings().stream()
            .filter(AdGroupRoleMapping::enabled)
            .filter(mapping -> adGroups.stream().anyMatch(group -> equalsIgnoreCase(group, mapping.adGroup())))
            .map(AdGroupRoleMapping::roleId)
            .map(this::normalizeRole)
            .forEach(resolved::add);

        metadataCatalogService.roles().stream()
            .filter(role -> hasExternalGroupMatch(role, adGroups))
            .map(RoleDefinition::id)
            .map(this::normalizeRole)
            .forEach(resolved::add);

        return Set.copyOf(resolved);
    }

    private boolean hasExternalGroupMatch(RoleDefinition role, List<String> adGroups) {
        return safeList(role.externalGroupNames()).stream()
            .anyMatch(group -> adGroups.stream().anyMatch(userGroup -> equalsIgnoreCase(userGroup, group)));
    }

    private String normalizeAuthority(String authority) {
        if (authority == null || authority.isBlank()) {
            return "";
        }
        if (authority.startsWith("ROLE_")) {
            return normalizeRole(authority.substring(5));
        }
        return normalizeRole(authority);
    }

    private String normalizeRole(String role) {
        return role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
    }

    private boolean equalsIgnoreCase(String left, String right) {
        return left != null && right != null && left.equalsIgnoreCase(right);
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }
}
