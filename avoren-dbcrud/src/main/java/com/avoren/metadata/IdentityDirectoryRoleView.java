package com.avoren.metadata;

import java.util.List;

public record IdentityDirectoryRoleView(
    String id,
    String name,
    String description,
    String sourceType,
    List<String> externalGroupNames,
    int permissionRuleCount,
    int directUserCount,
    int mappedUserCount,
    int externalGroupUserCount,
    int totalUserCount
) {
}
