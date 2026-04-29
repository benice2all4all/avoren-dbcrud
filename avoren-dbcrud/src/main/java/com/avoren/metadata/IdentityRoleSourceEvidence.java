package com.avoren.metadata;

import java.util.List;

public record IdentityRoleSourceEvidence(
    String sourceType,
    String roleId,
    String sourceId,
    String sourceLabel,
    String details,
    List<String> matchedGroups,
    boolean enabled
) {
}
