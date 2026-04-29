package com.avoren.connectors;

import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class SqlServerConnector extends JdbcMutationConnectorSupport {

    @Override
    public String systemType() {
        return "sqlserver";
    }

    @Override
    public boolean supportsTransactions() {
        return true;
    }

    @Override
    public Map<String, Object> capabilities() {
        return Map.of(
            "introspection", true,
            "bulkUpdate", true,
            "mutationExecution", true,
            "readback", true,
            "notes", "SQL Server JDBC mutation execution with connector readback support"
        );
    }

    @Override
    protected String buildReadbackSql(ConnectorReadbackPlan plan) {
        return "select top " + Math.max(plan.limit(), 1) + " " + String.join(", ", plan.columns())
            + " from " + plan.objectName()
            + " where " + whereClause(plan.matchCriteria())
            + orderByClause(plan.orderByColumns());
    }
}
