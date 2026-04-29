package com.avoren.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.demo")
public record DemoBootstrapProperties(
    boolean bootstrap,
    String adminUsername,
    String adminDisplayName,
    String adminEmail
) {

    public DemoBootstrapProperties {
        adminUsername = defaultIfBlank(adminUsername, "admin");
        adminDisplayName = defaultIfBlank(adminDisplayName, "Local Demo Admin");
        adminEmail = defaultIfBlank(adminEmail, "admin@rolecrud.demo");
    }

    private static String defaultIfBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
