package com.avoren.metadata.api;

public record ConnectionTestResult(
    boolean success,
    String message,
    String jdbcUrl,
    String driverClassName,
    String driverType,
    String validationQuery,
    boolean driverInstalled,
    String downloadUrl
) {
}
