package com.avoren.connectors;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.avoren.metadata.ConnectionReference;

public abstract class JdbcMutationConnectorSupport implements DatabaseConnector {

    @Override
    public boolean supportsMutationExecution() {
        return true;
    }

    @Override
    public boolean supportsReadback() {
        return true;
    }

    @Override
    public boolean supportsMatchingRowCount() {
        return true;
    }

    @Override
    public ConnectorExecutionResult executeMutation(ConnectionReference connectionReference, ConnectorMutationPlan plan) {
        return executeMutation(connectionReference, plan, new ConnectorExecutionOptions(false, null));
    }

    @Override
    public ConnectorExecutionResult executeMutation(
        ConnectionReference connectionReference,
        ConnectorMutationPlan plan,
        ConnectorExecutionOptions options
    ) {
        loadDriverIfPresent(connectionReference.driverClassName());
        String username = parameter(connectionReference, "username", "user");
        String password = parameter(connectionReference, "password");

        try (Connection connection = openConnection(connectionReference.jdbcUrl(), username, password)) {
            boolean transactional = options != null && options.transactional();
            if (transactional) {
                connection.setAutoCommit(false);
            }

            try (PreparedStatement statement = connection.prepareStatement(plan.sql())) {
                bindParameters(statement, plan.parameters());
                int affectedRows = statement.executeUpdate();
                if (transactional) {
                    connection.commit();
                }
                return new ConnectorExecutionResult(true, affectedRows, systemType());
            } catch (SQLException exception) {
                rollbackQuietly(connection, transactional);
                throw exception;
            } finally {
                resetAutoCommitQuietly(connection, transactional);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to execute mutation through connector: " + systemType(), exception);
        }
    }

    @Override
    public List<Map<String, Object>> executeReadback(ConnectionReference connectionReference, ConnectorReadbackPlan plan) {
        loadDriverIfPresent(connectionReference.driverClassName());
        String username = parameter(connectionReference, "username", "user");
        String password = parameter(connectionReference, "password");

        String sql = buildReadbackSql(plan);
        List<Object> parameters = new ArrayList<>(plan.matchCriteria().values());

        try (Connection connection = openConnection(connectionReference.jdbcUrl(), username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindParameters(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                while (resultSet.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (String column : plan.columns()) {
                        row.put(column, resultSet.getObject(column));
                    }
                    rows.add(row);
                }
                return List.copyOf(rows);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to execute readback through connector: " + systemType(), exception);
        }
    }

    protected abstract String buildReadbackSql(ConnectorReadbackPlan plan);
    @Override
    public int countMatchingRows(ConnectionReference connectionReference, ConnectorCountPlan plan) {
        loadDriverIfPresent(connectionReference.driverClassName());
        String username = parameter(connectionReference, "username", "user");
        String password = parameter(connectionReference, "password");

        String sql = buildCountSql(plan);
        List<Object> parameters = new ArrayList<>(plan.matchCriteria().values());

        try (Connection connection = openConnection(connectionReference.jdbcUrl(), username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindParameters(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return 0;
                }
                return resultSet.getInt(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to count matching rows through connector: " + systemType(), exception);
        }
    }

    protected String buildCountSql(ConnectorCountPlan plan) {
        return "select count(*) from " + plan.objectName() + " where " + whereClause(plan.matchCriteria());
    }

    protected String orderByClause(List<String> orderByColumns) {
        if (orderByColumns == null || orderByColumns.isEmpty()) {
            return "";
        }
        return " order by " + String.join(", ", orderByColumns);
    }

    protected Connection openConnection(String jdbcUrl, String username, String password) throws SQLException {
        if (username == null || username.isBlank()) {
            return DriverManager.getConnection(jdbcUrl);
        }
        return DriverManager.getConnection(jdbcUrl, username, password == null ? "" : password);
    }

    protected void bindParameters(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int index = 0; index < parameters.size(); index++) {
            statement.setObject(index + 1, parameters.get(index));
        }
    }

    protected String whereClause(Map<String, Object> matchCriteria) {
        return matchCriteria.entrySet().stream()
            .map(entry -> entry.getKey() + " = ?")
            .reduce((left, right) -> left + " and " + right)
            .orElse("1 = 1");
    }

    protected void rollbackQuietly(Connection connection, boolean transactional) {
        if (!transactional) {
            return;
        }
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Preserve the original exception from mutation execution.
        }
    }

    protected void resetAutoCommitQuietly(Connection connection, boolean transactional) {
        if (!transactional) {
            return;
        }
        try {
            connection.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Connection is closing anyway.
        }
    }

    protected String parameter(ConnectionReference connectionReference, String... keys) {
        if (connectionReference.parameters() == null) {
            return null;
        }
        for (String key : keys) {
            String value = connectionReference.parameters().get(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    protected void loadDriverIfPresent(String driverClassName) {
        if (driverClassName == null || driverClassName.isBlank()) {
            return;
        }
        try {
            Class.forName(driverClassName);
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("JDBC driver class not found: " + driverClassName, exception);
        }
    }
}
