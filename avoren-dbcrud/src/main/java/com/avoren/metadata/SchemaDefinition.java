package com.avoren.metadata;

public record SchemaDefinition(
    String id,
    String databaseId,
    String name,
    String nativeName,
    String description,
    boolean enabled
) {
}
