package com.avoren.metadata;

import java.util.List;

import com.avoren.metadata.enums.WidgetType;

public record FieldDefinition(
    String id,
    String name,
    String label,
    String sourceExpression,
    String dataType,
    boolean nullable,
    boolean editable,
    boolean required,
    boolean searchable,
    boolean sortable,
    WidgetType widgetType,
    List<String> validationRules,
    List<String> visibleToRoles,
    List<String> editableByRoles
) {
}
