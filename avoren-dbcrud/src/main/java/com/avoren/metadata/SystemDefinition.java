package com.avoren.metadata;

import com.avoren.metadata.enums.SystemType;

public record SystemDefinition(
    String id,
    String name,
    SystemType type,
    String description,
    String connectionRefId,
    boolean enabled
) {
}
