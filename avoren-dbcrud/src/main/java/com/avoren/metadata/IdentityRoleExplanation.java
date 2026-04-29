package com.avoren.metadata;

import java.util.List;

public record IdentityRoleExplanation(
    String roleId,
    String roleName,
    String description,
    String sourceType,
    List<String> externalGroupNames,
    List<IdentityRoleSourceEvidence> evidence,
    int evidenceCount
) {
}
