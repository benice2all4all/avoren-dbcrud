package com.avoren.metadata.api;

import java.util.List;
import java.util.Map;

public record ConnectionTestRequest(
    String id,
    String name,
    String environment,
    String driverType,
    String driverClassName,
    String host,
    Integer port,
    String databaseName,
    String jdbcUrl,
    String username,
    String password,
    String secretKey,
    List<String> allowedRoles,
    String notes,
    String validationQuery,
    Boolean enabled,
    Map<String, Object> options,
    Map<String, String> parameters
) {
}
