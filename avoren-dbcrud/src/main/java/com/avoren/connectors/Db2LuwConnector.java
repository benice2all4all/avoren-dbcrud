package com.avoren.connectors;

import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class Db2LuwConnector extends JdbcMutationConnectorSupport {

    @Override
    public String systemType() {
        return "db2luw";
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
            "notes", "Db2 LUW JDBC mutation execution foundation shared with Db2 for i"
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
