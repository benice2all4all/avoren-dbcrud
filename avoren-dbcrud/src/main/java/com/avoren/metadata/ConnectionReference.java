package com.avoren.metadata;

import java.util.List;
import java.util.Map;

public record ConnectionReference(
    String id,
    String name,
    String secretKey,
    String environment,
    String driverType,
    String driverClassName,
    String jdbcUrl,
    Map<String, Object> options,
    Map<String, String> parameters,
    String host,
    Integer port,
    String databaseName,
    List<String> allowedRoles,
    String notes,
    String validationQuery,
    Boolean enabled
) {
    public ConnectionReference(
        String id,
        String name,
        String secretKey,
        String environment,
        String driverType,
        String driverClassName,
        String jdbcUrl,
        Map<String, Object> options,
        Map<String, String> parameters
    ) {
        this(
            id,
            name,
            secretKey,
            environment,
            driverType,
            driverClassName,
            jdbcUrl,
            options,
            parameters,
            null,
            null,
            null,
            List.of(),
            null,
            null,
            true
        );
    }
}
