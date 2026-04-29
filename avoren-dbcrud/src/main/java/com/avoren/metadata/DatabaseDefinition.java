package com.avoren.metadata;

public record DatabaseDefinition(
    String id,
    String serverId,
    String name,
    String description,
    boolean enabled
) {
}
