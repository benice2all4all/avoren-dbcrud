package com.avoren.ddl.parser;

public record ParsedColumn(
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
