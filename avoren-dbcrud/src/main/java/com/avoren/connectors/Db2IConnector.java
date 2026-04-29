package com.avoren.connectors;

import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class Db2IConnector extends JdbcMutationConnectorSupport {

    @Override
    public String systemType() {
        return "db2i";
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
            "notes", "Db2 for i shares the Db2 JDBC mutation execution and readback foundation"
        );
    }

    @Override
    protected String buildReadbackSql(ConnectorReadbackPlan plan) {
        return "select " + String.join(", ", plan.columns())
            + " from " + plan.objectName()
            + " where " + whereClause(plan.matchCriteria())
            + orderByClause(plan.orderByColumns())
            + " fetch first " + Math.max(plan.limit(), 1) + " rows only";
    }
}
