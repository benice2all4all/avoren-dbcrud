package com.avoren.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
import com.avoren.persistence.entity.RuntimeMutationAuditEntity;
import com.avoren.persistence.repository.RuntimeMutationAuditRepository;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:runtime-mutation-audit-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RuntimeMutationAuditPersistenceIntegrationTests {

    private static final String CONNECTOR_JDBC_URL = "jdbc:h2:mem:runtimecrud-audit-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1";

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
    }

    @Test
    void executedConnectorMutationPersistsAuditEntryAndAppliesPerObjectTransactionPolicy() throws Exception {
        metadataCatalogService.saveEditor(buildEditor("editor:customer-audit", "sqlserver-test-system", "PER_OBJECT"));
        seedSqlServerSystem();

        mockMvc.perform(post("/api/runtime/editors/editor:customer-audit/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C300\",
                        \"name\": \"Audit Corp\",
                        \"status\": \"ACTIVE\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.executed").value(true))
            .andExpect(jsonPath("$.readbackRows[0].customer_id").value("C300"))
            .andExpect(jsonPath("$.warnings[2]").value("Transaction policy applied during connector execution: PER_OBJECT"));

        List<RuntimeMutationAuditEntity> entries = runtimeMutationAuditRepository.findAll();
        assertThat(entries).hasSize(1);

        RuntimeMutationAuditEntity entry = entries.get(0);
        assertThat(entry.isExecuted()).isTrue();
        assertThat(entry.isSimulated()).isFalse();
        assertThat(entry.getEditorId()).isEqualTo("editor:customer-audit");
        assertThat(entry.getConnectorType()).isEqualTo("sqlserver");
        assertThat(entry.getTransactionPolicy()).isEqualTo("PER_OBJECT");
        assertThat(entry.getValuesJson()).contains("C300");
        assertThat(entry.getWarningsJson()).contains("Transaction policy applied during connector execution: PER_OBJECT");
    }

    @Test
    void simulatedMutationStillPersistsAuditEntryWithNonTransactionalPolicy() throws Exception {
        metadataCatalogService.saveEditor(buildEditor("editor:customer-simulated", "erp.dbo", "NONE"));

        mockMvc.perform(post("/api/runtime/editors/editor:customer-simulated/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C301\",
                        \"name\": \"Simulated Corp\",
                        \"status\": \"ACTIVE\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.simulated").value(true));

        List<RuntimeMutationAuditEntity> entries = runtimeMutationAuditRepository.findAll();
        assertThat(entries).hasSize(1);

        RuntimeMutationAuditEntity entry = entries.get(0);
        assertThat(entry.isExecuted()).isFalse();
        assertThat(entry.isSimulated()).isTrue();
        assertThat(entry.getTransactionPolicy()).isEqualTo("NONE");
        assertThat(entry.getConnectorType()).isNull();
        assertThat(entry.getAuditMessage()).contains("audit enabled");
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
            "Runtime CRUD connector execution test",
            "sqlserver-test-conn",
            true
        ));
    }

    private EditorDefinition buildEditor(String id, String systemId, String transactionPolicy) {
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
            transactionPolicy,
            List.of(
                new FieldDefinition(
                    "customer_id",
                    "customer_id",
                    "Customer ID",
                    "customer_id",
                    "varchar",
                    false,
                    false,
                    true,
                    true,
                    true,
                    WidgetType.TEXT,
                    List.of(),
                    List.of(),
                    List.of()
                ),
                new FieldDefinition(
                    "name",
                    "name",
                    "Name",
                    "name",
                    "varchar",
                    false,
                    true,
                    true,
                    true,
                    true,
                    WidgetType.TEXT,
                    List.of(),
                    List.of(),
                    List.of()
                ),
                new FieldDefinition(
                    "status",
                    "status",
                    "Status",
                    "status",
                    "varchar",
                    false,
                    true,
                    false,
                    true,
                    true,
                    WidgetType.TEXT,
                    List.of(),
                    List.of(),
                    List.of()
                )
            ),
            List.of(),
            List.of(new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of(), Map.of())),
            List.of("editor-user")
        );
    }

    private void seedUsers() {
        identityAdminService.saveUser(new DirectoryUser(
            "user-600",
            "editor-operator",
            "Editor Operator",
            "editor@example.com",
            List.of(),
            List.of("editor-user"),
            true
        ));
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
