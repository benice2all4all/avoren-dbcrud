package com.avoren.metadata;

import java.util.Map;

public record BatchJobDefinition(
    String id,
    String editorId,
    String name,
    String operationType,
    String selectionLogic,
    Map<String, Object> updateSpec,
    boolean approvalRequired,
    int chunkSize,
    int warningThreshold,
    int maxRowLimit
) {
}
