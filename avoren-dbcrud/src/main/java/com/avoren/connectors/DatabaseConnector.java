package com.avoren.connectors;

import java.util.List;
import java.util.Map;

import com.avoren.metadata.ConnectionReference;

public interface DatabaseConnector {

    String systemType();

    boolean supportsTransactions();

    Map<String, Object> capabilities();

    default boolean supportsMutationExecution() {
        return false;
    }

    default ConnectorExecutionResult executeMutation(ConnectionReference connection, ConnectorMutationPlan plan) {
        throw new UnsupportedOperationException("Mutation execution is not implemented for connector: " + systemType());
    }

    default ConnectorExecutionResult executeMutation(
        ConnectionReference connection,
        ConnectorMutationPlan plan,
        ConnectorExecutionOptions options
    ) {
        return executeMutation(connection, plan);
    }

    default boolean supportsReadback() {
        return false;
    }

    default List<Map<String, Object>> executeReadback(ConnectionReference connection, ConnectorReadbackPlan plan) {
        throw new UnsupportedOperationException("Readback is not implemented for connector: " + systemType());
    }

    default boolean supportsMatchingRowCount() {
        return false;
    }

    default int countMatchingRows(ConnectionReference connection, ConnectorCountPlan plan) {
        throw new UnsupportedOperationException("Matching-row count is not implemented for connector: " + systemType());
    }
}

