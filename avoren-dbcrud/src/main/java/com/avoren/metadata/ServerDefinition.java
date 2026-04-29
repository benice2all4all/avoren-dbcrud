package com.avoren.metadata;

public record ServerDefinition(
    String id,
    String name,
    String host,
    Integer port,
    String description,
    String connectionRefId,
    boolean enabled
) {
}
