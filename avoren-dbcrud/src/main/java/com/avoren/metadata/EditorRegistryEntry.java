package com.avoren.metadata;

import java.util.List;

import com.avoren.metadata.enums.EditorStatus;

public record EditorRegistryEntry(
    String id,
    String editorKey,
    String title,
    String systemId,
    String schemaId,
    String objectName,
    String purpose,
    String owner,
    EditorStatus status,
    List<String> tags,
    String description
) {
}
