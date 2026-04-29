package com.avoren.metadata;

public record GeneratorInputDefinition(
    String name,
    String label,
    String dataType,
    boolean required,
    String defaultValue,
    String helpText
) {
}
