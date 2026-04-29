package com.avoren.metadata;

public record IdentityDirectoryCounts(
    int users,
    int activeUsers,
    int groups,
    int mappings,
    int roles,
    int effectiveAssignments
) {
}
