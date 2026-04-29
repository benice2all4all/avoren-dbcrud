package com.avoren.crud;

public record CrudExecutionMetadata(
    int requestedTargetCount,
    int affectedRowCount,
    String executionMode,
    Integer verifiedMatchCount
) {
}
