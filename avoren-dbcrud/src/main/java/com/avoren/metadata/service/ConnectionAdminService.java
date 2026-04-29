package com.avoren.metadata.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.api.ConnectionDriverDescriptor;
import com.avoren.metadata.api.ConnectionTestRequest;
import com.avoren.metadata.api.ConnectionTestResult;

@Service
public class ConnectionAdminService {

    private static final Map<String, DriverTemplate> DRIVER_TEMPLATES = Map.of(
        "sqlserver", new DriverTemplate(
            "sqlserver",
            "SQL Server",
            "com.microsoft.sqlserver.jdbc.SQLServerDriver",
            1433,
            "select 1",
            "https://learn.microsoft.com/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server",
            "jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=true;trustServerCertificate=true"
        ),
        "db2i", new DriverTemplate(
            "db2i",
            "Db2 for i",
            "com.ibm.as400.access.AS400JDBCDriver",
            446,
            "select 1 from sysibm.sysdummy1",
            "https://www.ibm.com/support/pages/ibm-i-access-client-solutions",
            "jdbc:as400://%s:%d/%s;naming=system;errors=full"
        ),
        "db2luw", new DriverTemplate(
            "db2luw",
            "Db2 LUW",
            "com.ibm.db2.jcc.DB2Driver",
            50000,
            "select 1 from sysibm.sysdummy1",
            "https://www.ibm.com/docs/en/db2/11.5.x?topic=applications-downloading-db2-jdbc-sqlj-drivers",
            "jdbc:db2://%s:%d/%s"
        )
    );

    private final MetadataCatalogService metadataCatalogService;

    public ConnectionAdminService(MetadataCatalogService metadataCatalogService) {
        this.metadataCatalogService = metadataCatalogService;
    }

    public List<ConnectionDriverDescriptor> drivers() {
        return DRIVER_TEMPLATES.values().stream()
            .map(template -> new ConnectionDriverDescriptor(
                template.type(),
                template.label(),
                template.driverClassName(),
                template.defaultPort(),
                template.sampleJdbcUrl("server.example.internal", template.defaultPort(), "SAMPLEDB"),
                template.validationQuery(),
                template.downloadUrl(),
                isDriverInstalled(template.driverClassName())
            ))
            .sorted((left, right) -> left.label().compareToIgnoreCase(right.label()))
            .toList();
    }

    public ConnectionReference findConnection(String connectionId) {
        ConnectionReference connection = metadataCatalogService.findConnection(connectionId);
        if (connection == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Connection not found: " + connectionId);
        }
        return connection;
    }

    public ConnectionTestResult test(ConnectionTestRequest request) {
        ConnectionDraft draft = normalize(request);
        DriverManager.setLoginTimeout(5);

        if (!isDriverInstalled(draft.driverClassName())) {
            return new ConnectionTestResult(
                false,
                "JDBC driver is not installed. Download it first, then test again.",
                draft.jdbcUrl(),
                draft.driverClassName(),
                draft.driverType(),
                draft.validationQuery(),
                false,
                draft.downloadUrl()
            );
        }

        try {
            Class.forName(draft.driverClassName());
        } catch (ClassNotFoundException exception) {
            return new ConnectionTestResult(
                false,
                "JDBC driver class could not be loaded.",
                draft.jdbcUrl(),
                draft.driverClassName(),
                draft.driverType(),
                draft.validationQuery(),
                false,
                draft.downloadUrl()
            );
        }

        try (Connection connection = openConnection(draft);
             PreparedStatement statement = connection.prepareStatement(draft.validationQuery());
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return new ConnectionTestResult(
                    true,
                    "Connection succeeded.",
                    draft.jdbcUrl(),
                    draft.driverClassName(),
                    draft.driverType(),
                    draft.validationQuery(),
                    true,
                    draft.downloadUrl()
                );
            }
            return new ConnectionTestResult(
                false,
                "Connected, but the validation query returned no rows.",
                draft.jdbcUrl(),
                draft.driverClassName(),
                draft.driverType(),
                draft.validationQuery(),
                true,
                draft.downloadUrl()
            );
        } catch (SQLException exception) {
            return new ConnectionTestResult(
                false,
                failureMessage(draft, exception),
                draft.jdbcUrl(),
                draft.driverClassName(),
                draft.driverType(),
                draft.validationQuery(),
                true,
                draft.downloadUrl()
            );
        }
    }

    public ConnectionReference create(ConnectionTestRequest request) {
        ConnectionDraft normalized = normalize(request);
        if (normalized.id() == null || normalized.id().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Connection ID is required.");
        }
        ConnectionTestResult testResult = test(request);
        return metadataCatalogService.saveConnection(normalized.withTestResult(testResult).toConnectionReference());
    }

    public ConnectionReference update(String connectionId, ConnectionTestRequest request) {
        ConnectionTestResult testResult = test(request);
        ConnectionDraft normalized = normalize(request);
        return metadataCatalogService.saveConnection(normalized.withId(connectionId).withTestResult(testResult).toConnectionReference());
    }

    private ConnectionDraft normalize(ConnectionTestRequest request) {
        String driverType = normalizeType(request.driverType());
        DriverTemplate template = Optional.ofNullable(DRIVER_TEMPLATES.get(driverType))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported driver type: " + request.driverType()));

        String host = trimToNull(request.host());
        Integer port = request.port() == null ? template.defaultPort() : request.port();
        String databaseName = trimToNull(request.databaseName());
        String jdbcUrl = trimToNull(request.jdbcUrl());
        if (jdbcUrl == null && host != null && databaseName != null) {
            jdbcUrl = template.sampleJdbcUrl(host, port, databaseName);
        }
        if (jdbcUrl == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A JDBC URL or host/database combination is required.");
        }

        String driverClassName = trimToNull(request.driverClassName());
        if (driverClassName == null) {
            driverClassName = template.driverClassName();
        }

        Map<String, Object> options = new LinkedHashMap<>();
        if (request.options() != null) {
            options.putAll(request.options());
        }

        String authMode = stringOption(options, "authMode");
        boolean windowsAuth = "WINDOWS_AUTH".equalsIgnoreCase(authMode) && "sqlserver".equals(driverType);

        Map<String, String> parameters = new LinkedHashMap<>();
        if (request.parameters() != null) {
            parameters.putAll(request.parameters());
        }
        if (!windowsAuth) {
            putIfHasText(parameters, "username", request.username());
            putIfHasText(parameters, "password", request.password());
        }

        return new ConnectionDraft(
            trimToNull(request.id()),
            fallback(trimToNull(request.name()), trimToNull(request.id()), host == null ? "New connection" : host),
            trimToNull(request.environment()),
            driverType,
            driverClassName,
            host,
            port,
            databaseName,
            jdbcUrl,
            trimToNull(request.secretKey()),
            List.copyOf(request.allowedRoles() == null ? List.of() : request.allowedRoles().stream().filter(role -> role != null && !role.isBlank()).toList()),
            trimToNull(request.notes()),
            fallback(trimToNull(request.validationQuery()), template.validationQuery()),
            request.enabled() == null ? true : request.enabled(),
            Map.copyOf(options),
            Map.copyOf(parameters),
            template.downloadUrl()
        );
    }

    private Connection openConnection(ConnectionDraft draft) throws SQLException {
        String username = draft.parameters().get("username");
        String password = draft.parameters().get("password");
        if (username == null || username.isBlank()) {
            return DriverManager.getConnection(draft.jdbcUrl());
        }
        return DriverManager.getConnection(draft.jdbcUrl(), username, password == null ? "" : password);
    }

    private boolean isDriverInstalled(String driverClassName) {
        try {
            Class.forName(driverClassName);
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }

    private String normalizeType(String type) {
        return type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String fallback(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private void putIfHasText(Map<String, String> map, String key, String value) {
        if (value != null && !value.isBlank()) {
            map.put(key, value);
        }
    }

    private String failureMessage(ConnectionDraft draft, SQLException exception) {
        String message = rootMessage(exception);
        if (draft.windowsAuth()) {
            return message + " Integrated auth may require Kerberos/AD configuration on the app host before SQL Server will accept it.";
        }
        return message;
    }

    private String stringOption(Map<String, Object> options, String key) {
        if (options == null) {
            return null;
        }
        Object value = options.get(key);
        return value == null ? null : value.toString();
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? throwable.getMessage() : current.getMessage();
    }

    private record DriverTemplate(
        String type,
        String label,
        String driverClassName,
        Integer defaultPort,
        String validationQuery,
        String downloadUrl,
        String jdbcPattern
    ) {
        String sampleJdbcUrl(String host, Integer port, String databaseName) {
            return jdbcPattern.formatted(host, port, databaseName);
        }
    }

    private record ConnectionDraft(
        String id,
        String name,
        String environment,
        String driverType,
        String driverClassName,
        String host,
        Integer port,
        String databaseName,
        String jdbcUrl,
        String secretKey,
        List<String> allowedRoles,
        String notes,
        String validationQuery,
        Boolean enabled,
        Map<String, Object> options,
        Map<String, String> parameters,
        String downloadUrl
    ) {
        boolean windowsAuth() {
            Object authMode = options == null ? null : options.get("authMode");
            return "sqlserver".equalsIgnoreCase(driverType)
                && authMode != null
                && "WINDOWS_AUTH".equalsIgnoreCase(authMode.toString());
        }
        ConnectionDraft withId(String value) {
            return new ConnectionDraft(
                value,
                name,
                environment,
                driverType,
                driverClassName,
                host,
                port,
                databaseName,
                jdbcUrl,
                secretKey,
                allowedRoles,
                notes,
                validationQuery,
                enabled,
                options,
                parameters,
                downloadUrl
            );
        }

        ConnectionDraft withTestResult(ConnectionTestResult testResult) {
            Map<String, Object> updatedOptions = new LinkedHashMap<>(options);
            updatedOptions.put("lastTestSuccessful", testResult.success());
            updatedOptions.put("lastTestMessage", testResult.message());
            updatedOptions.put("lastTestedDriverInstalled", testResult.driverInstalled());
            updatedOptions.put("lastTestedAt", java.time.Instant.now().toString());
            return new ConnectionDraft(
                id,
                name,
                environment,
                driverType,
                driverClassName,
                host,
                port,
                databaseName,
                jdbcUrl,
                secretKey,
                allowedRoles,
                notes,
                validationQuery,
                enabled,
                Map.copyOf(updatedOptions),
                parameters,
                downloadUrl
            );
        }

        ConnectionReference toConnectionReference() {
            return new ConnectionReference(
                id,
                name,
                secretKey,
                environment,
                driverType,
                driverClassName,
                jdbcUrl,
                options,
                parameters,
                host,
                port,
                databaseName,
                allowedRoles,
                notes,
                validationQuery,
                enabled
            );
        }
    }
}
