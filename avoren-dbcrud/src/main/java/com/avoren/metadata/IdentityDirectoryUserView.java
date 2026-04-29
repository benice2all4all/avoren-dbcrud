package com.avoren.metadata;

import java.util.List;

public record IdentityDirectoryUserView(
    String id,
    String username,
    String displayName,
    String email,
    List<String> adGroups,
    List<String> localRoles,
    List<String> mappedRoles,
    List<String> externalGroupRoles,
    List<String> effectiveRoles,
    boolean enabled
) {
}
