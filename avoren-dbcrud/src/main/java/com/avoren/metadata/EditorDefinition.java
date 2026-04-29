package com.avoren.metadata;

import java.util.List;
import java.util.Map;

import com.avoren.metadata.enums.ObjectType;

public record EditorDefinition(
    String id,
    String name,
    String systemId,
    String baseObject,
    ObjectType objectType,
    List<String> primaryKeyFields,
    List<String> defaultSortFields,
    Map<String, Object> defaultFilters,
    boolean allowCreate,
    boolean allowUpdate,
    boolean allowDelete,
    boolean allowBulkUpdate,
    AuditPolicy auditPolicy,
    String transactionPolicy,
    List<FieldDefinition> fields,
    List<RelationshipDefinition> relationships,
    List<ActionDefinition> actions,
    List<String> allowedRoles
) {
}
