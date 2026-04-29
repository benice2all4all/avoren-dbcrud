package com.avoren.metadata;

import com.avoren.metadata.enums.RelationshipType;

public record ObjectRelationshipDefinition(
    String id,
    String sourceObjectId,
    String sourceColumn,
    String targetObjectId,
    String targetColumn,
    RelationshipType relationshipType,
    boolean inferred,
    String expression,
    String notes,
    boolean enabled
) {
}
