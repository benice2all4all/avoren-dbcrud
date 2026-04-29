package com.avoren.metadata.api;

public record ConnectionDriverDescriptor(
    String type,
    String label,
    String driverClassName,
    Integer defaultPort,
    String sampleJdbcUrl,
    String validationQuery,
    String downloadUrl,
    boolean installed
) {
}
