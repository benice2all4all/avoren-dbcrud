package com.avoren.connectors;

public record ConnectorExecutionResult(
    boolean executed,
    int affectedRows,
    String connectorType
) {
}
