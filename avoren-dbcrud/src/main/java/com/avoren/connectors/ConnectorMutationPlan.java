package com.avoren.connectors;

import java.util.List;

import com.avoren.crud.CrudMutationType;

public record ConnectorMutationPlan(
    CrudMutationType mutationType,
    String objectName,
    String sql,
    List<Object> parameters,
    int expectedTargetCount
) {
}
