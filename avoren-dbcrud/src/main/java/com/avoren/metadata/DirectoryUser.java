package com.avoren.metadata;

import java.util.List;

public record DirectoryUser(
    String id,
    String username,
    String displayName,
    String email,
    List<String> adGroups,
    List<String> localRoles,
    boolean enabled
) {
}
