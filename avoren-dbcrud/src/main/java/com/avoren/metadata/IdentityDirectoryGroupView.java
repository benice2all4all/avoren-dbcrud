package com.avoren.metadata;

import java.util.List;

public record IdentityDirectoryGroupView(
    String name,
    List<String> members,
    List<String> mappedRoleIds,
    List<String> externalRoleIds,
    int memberCount,
    int effectiveRoleCount
) {
}
