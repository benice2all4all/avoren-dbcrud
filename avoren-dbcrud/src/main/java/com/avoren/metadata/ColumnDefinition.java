package com.avoren.metadata;

public record ColumnDefinition(
    String id,
    String name,
    String nativeType,
    Integer length,
    Integer scale,
    boolean nullable,
    boolean primaryKey,
    boolean foreignKey,
    String defaultValue
) {
}
