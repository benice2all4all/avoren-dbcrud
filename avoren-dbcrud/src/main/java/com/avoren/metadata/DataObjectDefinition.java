package com.avoren.metadata;

import java.util.List;

import com.avoren.metadata.enums.DataObjectType;

public record DataObjectDefinition(
    String id,
    String schemaId,
    String name,
    DataObjectType type,
    String description,
    List<ColumnDefinition> columns,
    boolean generateDefaultEditor,
    boolean enabled
) {
}
