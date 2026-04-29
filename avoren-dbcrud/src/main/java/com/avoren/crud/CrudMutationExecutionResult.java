package com.avoren.crud;

import java.util.List;
import java.util.Map;

public record CrudMutationExecutionResult(
    String editorId,
    CrudMutationType mutationType,
    boolean executable,
    boolean executed,
    boolean simulated,
    int targetCount,
    String objectName,
    String sqlPreview,
    Map<String, Object> values,
    Map<String, Object> matchCriteria,
    CrudExecutionMetadata execution,
    List<Map<String, Object>> readbackRows,
    CrudReadbackInfo readback,
    String auditMessage,
    List<String> warnings
) {
}
