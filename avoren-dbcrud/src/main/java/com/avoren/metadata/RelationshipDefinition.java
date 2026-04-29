package com.avoren.metadata;

import com.avoren.metadata.enums.RelationshipType;

public record RelationshipDefinition(
    String id,
    String name,
    String sourceEditorId,
    String targetEditorId,
    RelationshipType relationshipType,
    String joinDefinition,
    String displayMode,
    boolean allowNavigation
) {
}
