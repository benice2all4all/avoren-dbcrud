package com.avoren.metadata;

import java.util.List;

public record IdentityDirectorySnapshot(
    IdentityDirectoryCounts counts,
    List<IdentityDirectoryUserView> users,
    List<IdentityDirectoryGroupView> groups,
    List<IdentityDirectoryMappingView> mappings,
    List<IdentityDirectoryRoleView> roles
) {
}
