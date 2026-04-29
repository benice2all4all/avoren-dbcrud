package com.avoren.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.avoren.identity.service.IdentityAdminService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.SystemDefinition;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.SystemType;
import com.avoren.metadata.enums.WidgetType;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.persistence.repository.RuntimeMutationAuditRepository;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:runtime-audit-history-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RuntimeAuditHistoryControllerTests {

    private static final String CONNECTOR_JDBC_URL = "jdbc:h2:mem:runtime-audit-history-connector;MODE=MSSQLServer;DB_CLOSE_DELAY=-1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MetadataCatalogService metadataCatalogService;

    @Autowired
    private IdentityAdminService identityAdminService;

    @Autowired
    private RuntimeMutationAuditRepository runtimeMutationAuditRepository;

    @BeforeEach
    void setup() throws Exception {
        runtimeMutationAuditRepository.deleteAll();
        createExternalCustomerTable();
        seedUsers();
        seedSqlServerSystem();
        metadataCatalogService.saveEditor(buildEditor("editor:customer-audit-history", "sqlserver-test-system"));
    }

    @Test
    void editorHistoryReturnsStructuredAuditEntriesAndSupportsFilters() throws Exception {
        executeCreate("C701", "ACTIVE");
        executeCreate("C702", "ACTIVE");

        mockMvc.perform(get("/api/runtime/editors/editor:customer-audit-history/history")
                .with(user("editor-operator").roles("USER"))
                .param("executed", "true")
                .param("limit", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].editorId").value("editor:customer-audit-history"))
            .andExpect(jsonPath("$[0].mutationType").value("CREATE"))
            .andExpect(jsonPath("$[0].values.customer_id").exists())
            .andExpect(jsonPath("$[0].warnings[0]").value("Mutation executed through connector: sqlserver"));
    }

    @Test
    void auditDetailRequiresEditorAccess() throws Exception {
        executeCreate("C703", "ACTIVE");
        Long auditId = runtimeMutationAuditRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/runtime/audit/{auditId}", auditId)
                .with(user("editor-operator").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(auditId))
            .andExpect(jsonPath("$.sqlPreview").value("insert into customer (customer_id, name, status) values ('C703', 'Audit C703', 'ACTIVE')"));

        mockMvc.perform(get("/api/runtime/audit/{auditId}", auditId)
                .with(user("viewer-only").roles("USER")))
            .andExpect(status().isForbidden());
    }

    private void executeCreate(String customerId, String statusValue) throws Exception {
        mockMvc.perform(post("/api/runtime/editors/editor:customer-audit-history/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"%s\",
                        \"name\": \"Audit %s\",
                        \"status\": \"%s\"
                      }
                    }
                    """.formatted(customerId, customerId, statusValue)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.executed").value(true));
    }

    private void seedUsers() {
        identityAdminService.saveUser(new DirectoryUser(
            "user-800",
            "editor-operator",
            "Editor Operator",
            "editor@example.com",
            List.of(),
            List.of("editor-user"),
            true
        ));
        identityAdminService.saveUser(new DirectoryUser(
            "user-801",
            "viewer-only",
            "Viewer Only",
            "viewer@example.com",
            List.of(),
            List.of("viewer"),
            true
        ));
    }

    private void seedSqlServerSystem() {
        metadataCatalogService.saveConnection(new ConnectionReference(
            "sqlserver-test-conn",
            "SQL Server Test Connection",
            null,
            "test",
            "jdbc-h2",
            "org.h2.Driver",
            CONNECTOR_JDBC_URL,
            Map.of(),
            Map.of("username", "sa", "password", "")
        ));
        metadataCatalogService.saveSystem(new SystemDefinition(
            "sqlserver-test-system",
            "SQL Server Test System",
            SystemType.SQL_SERVER,
            "Runtime audit history test",
            "sqlserver-test-conn",
            true
        ));
    }

    private EditorDefinition buildEditor(String id, String systemId) {
        return new EditorDefinition(
            id,
            "Customer Maintenance",
            systemId,
            "customer",
            ObjectType.TABLE,
            List.of("customer_id"),
            List.of("customer_id"),
            Map.of(),
            true,
            true,
            false,
            true,
            new AuditPolicy(true, true, true, true, true),
            "PER_OBJECT",
            List.of(
                new FieldDefinition("customer_id", "customer_id", "Customer ID", "customer_id", "varchar", false, false, true, true, true, WidgetType.TEXT, List.of(), List.of(), List.of()),
                new FieldDefinition("name", "name", "Name", "name", "varchar", false, true, true, true, true, WidgetType.TEXT, List.of(), List.of(), List.of()),
                new FieldDefinition("status", "status", "Status", "status", "varchar", false, true, false, true, true, WidgetType.TEXT, List.of(), List.of(), List.of())
            ),
            List.of(),
            List.of(new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of(), Map.of())),
            List.of("editor-user")
        );
    }

    private void createExternalCustomerTable() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection connection = DriverManager.getConnection(CONNECTOR_JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("drop table if exists customer");
            statement.execute("create table customer (customer_id varchar(50) primary key, name varchar(255) not null, status varchar(50))");
        }
    }
}
