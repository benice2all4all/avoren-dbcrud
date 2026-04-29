package com.avoren.metadata;

public record IdentityDirectoryMappingView(
    String id,
    String adGroup,
    String roleId,
    String roleName,
    boolean enabled,
    String notes,
    int matchedUserCount
) {
}
