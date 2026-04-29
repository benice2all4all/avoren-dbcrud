package com.avoren.metadata;

import java.util.List;

public record IdentityAccessExplanation(
    String userId,
    String username,
    String displayName,
    String email,
    boolean enabled,
    List<String> adGroups,
    List<String> effectiveRoles,
    List<IdentityRoleExplanation> roleExplanations,
    int localRoleCount,
    int mappingMatchCount,
    int metadataRoleMatchCount
) {
}
