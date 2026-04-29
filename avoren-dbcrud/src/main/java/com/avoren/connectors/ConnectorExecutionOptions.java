package com.avoren.connectors;

public record ConnectorExecutionOptions(
    boolean transactional,
    String transactionPolicy
) {
}
