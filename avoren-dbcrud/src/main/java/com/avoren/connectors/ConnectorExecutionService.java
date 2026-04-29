package com.avoren.connectors;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.SystemDefinition;

@Service
public class ConnectorExecutionService {

    private final Map<String, DatabaseConnector> connectorsBySystemType;

    public ConnectorExecutionService(List<DatabaseConnector> connectors) {
        this.connectorsBySystemType = connectors.stream()
            .collect(Collectors.toUnmodifiableMap(
                connector -> normalize(connector.systemType()),
                Function.identity()
            ));
    }

    public Optional<ConnectorExecutionResult> execute(
        SystemDefinition system,
        ConnectionReference connection,
        ConnectorMutationPlan plan,
        ConnectorExecutionOptions options
    ) {
        if (system == null || connection == null) {
            return Optional.empty();
        }

        DatabaseConnector connector = connectorFor(system).orElse(null);
        if (connector == null || !connector.supportsMutationExecution()) {
            return Optional.empty();
        }

        try {
            return Optional.of(connector.executeMutation(connection, plan, options));
        } catch (IllegalStateException exception) {
            return Optional.empty();
        }
    }

    public boolean supportsTransactions(SystemDefinition system) {
        return connectorFor(system)
            .filter(DatabaseConnector::supportsMutationExecution)
            .map(DatabaseConnector::supportsTransactions)
            .orElse(false);
    }


    public Optional<Integer> countMatchingRows(
        SystemDefinition system,
        ConnectionReference connection,
        ConnectorCountPlan plan
    ) {
        if (system == null || connection == null) {
            return Optional.empty();
        }

        DatabaseConnector connector = connectorFor(system).orElse(null);
        if (connector == null || !connector.supportsMatchingRowCount()) {
            return Optional.empty();
        }

        try {
            return Optional.of(connector.countMatchingRows(connection, plan));
        } catch (IllegalStateException exception) {
            return Optional.empty();
        }
    }

    public Optional<List<Map<String, Object>>> readback(
        SystemDefinition system,
        ConnectionReference connection,
        ConnectorReadbackPlan plan
    ) {
        if (system == null || connection == null) {
            return Optional.empty();
        }

        DatabaseConnector connector = connectorFor(system).orElse(null);
        if (connector == null || !connector.supportsReadback()) {
            return Optional.empty();
        }

        try {
            return Optional.of(connector.executeReadback(connection, plan));
        } catch (IllegalStateException exception) {
            return Optional.empty();
        }
    }

    private Optional<DatabaseConnector> connectorFor(SystemDefinition system) {
        if (system == null || system.type() == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(connectorsBySystemType.get(normalize(system.type().name())));
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("_", "").replace("-", "").trim().toLowerCase(Locale.ROOT);
    }
}
