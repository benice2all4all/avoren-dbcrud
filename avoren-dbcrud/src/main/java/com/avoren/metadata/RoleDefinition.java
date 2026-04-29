package com.avoren.metadata;

import java.util.List;

public record RoleDefinition(
    String id,
    String name,
    String description,
    String sourceType,
    List<String> externalGroupNames,
    List<PermissionRule> permissionRules
) {
}
