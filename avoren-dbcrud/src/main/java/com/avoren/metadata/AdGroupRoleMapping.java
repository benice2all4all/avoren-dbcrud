package com.avoren.metadata;

public record AdGroupRoleMapping(
    String id,
    String adGroup,
    String roleId,
    boolean enabled,
    String notes
) {
}
