package com.avoren.connectors;

import java.util.Map;

public record ConnectorCountPlan(
    String objectName,
    Map<String, Object> matchCriteria
) {
}
