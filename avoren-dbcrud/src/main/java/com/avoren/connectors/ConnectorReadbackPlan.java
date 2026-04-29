package com.avoren.connectors;

import java.util.List;
import java.util.Map;

public record ConnectorReadbackPlan(
    String objectName,
    List<String> columns,
    Map<String, Object> matchCriteria,
    List<String> orderByColumns,
    int limit
) {
}
