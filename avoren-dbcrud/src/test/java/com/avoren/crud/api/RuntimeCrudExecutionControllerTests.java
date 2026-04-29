package com.avoren.crud.api;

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
import com.avoren.metadata.enums.SystemType;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.WidgetType;

@SpringBootTest(properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.batch.BatchAutoConfiguration"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RuntimeCrudExecutionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MetadataCatalogService metadataCatalogService;

    @Autowired
    private IdentityAdminService identityAdminService;

    @Test
    void createExecutionBuildsSimulationPlanWhenPayloadIsValid() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C100\",
                        \"name\": \"Acme Corp\",
                        \"status\": \"ACTIVE\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.simulated").value(true))
            .andExpect(jsonPath("$.executed").value(false))
            .andExpect(jsonPath("$.sqlPreview").value("insert into customer (customer_id, name, status) values ('C100', 'Acme Corp', 'ACTIVE')"))
            .andExpect(jsonPath("$.execution.executionMode").value("SIMULATED"))
            .andExpect(jsonPath("$.execution.requestedTargetCount").value(1));
    }

    @Test
    void createExecutionRunsThroughSqlServerConnectorWhenSystemAndConnectionExist() throws Exception {
        seedUsers();
        seedSqlServerBackedEditor("editor:customer-live", "sqlserver-test-system");
        createExternalCustomerTable("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-live/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C200\",
                        \"name\": \"Live Corp\",
                        \"status\": \"ACTIVE\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.simulated").value(false))
            .andExpect(jsonPath("$.executed").value(true))
            .andExpect(jsonPath("$.targetCount").value(1))
            .andExpect(jsonPath("$.readbackRows.length()").value(1))
            .andExpect(jsonPath("$.readbackRows[0].customer_id").value("C200"))
            .andExpect(jsonPath("$.readbackRows[0].name").value("Live Corp"))
            .andExpect(jsonPath("$.execution.executionMode").value("EXECUTED"))
            .andExpect(jsonPath("$.execution.affectedRowCount").value(1))
            .andExpect(jsonPath("$.readback.attempted").value(true))
            .andExpect(jsonPath("$.warnings[0]").value("Mutation executed through connector: sqlserver"));
    }

    @Test
    void createExecutionFallsBackToSimulationWhenConnectorDriverIsUnavailable() throws Exception {
        seedUsers();
        seedBrokenSqlServerEditor("editor:customer-demo-fallback", "sqlserver-demo-fallback-system");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-demo-fallback/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C299\",
                        \"name\": \"Driverless Demo Corp\",
                        \"status\": \"ACTIVE\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.simulated").value(true))
            .andExpect(jsonPath("$.executed").value(false))
            .andExpect(jsonPath("$.execution.executionMode").value("SIMULATED"))
            .andExpect(jsonPath("$.warnings[0]").value("Execution remains simulated because connector execution was unavailable for system type: SQL_SERVER"));
    }

    @Test
    void executedUpdateReturnsReadbackRowsForTheMutatedRecord() throws Exception {
        seedUsers();
        seedSqlServerBackedEditor("editor:customer-live-update", "sqlserver-test-system-update");
        createExternalCustomerTable("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1");
        insertExternalCustomerRow("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "C201", "Before Corp", "ACTIVE");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-live-update/mutations/update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"matchCriteria\": {
                        \"customer_id\": \"C201\"
                      },
                      \"values\": {
                        \"name\": \"After Corp\",
                        \"status\": \"SUSPENDED\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.executed").value(true))
            .andExpect(jsonPath("$.readbackRows.length()").value(1))
            .andExpect(jsonPath("$.readbackRows[0].customer_id").value("C201"))
            .andExpect(jsonPath("$.readbackRows[0].name").value("After Corp"))
            .andExpect(jsonPath("$.readbackRows[0].status").value("SUSPENDED"));
    }

    @Test
    void createExecutionRunsThroughDb2LuwConnectorWhenSystemAndConnectionExist() throws Exception {
        seedUsers();
        seedDb2BackedEditor("editor:customer-db2-live", "db2luw-test-system", SystemType.DB2_LUW, "db2luw-test-conn");
        createExternalCustomerTable("jdbc:h2:mem:runtimecrud-db2luw;MODE=DB2;DB_CLOSE_DELAY=-1");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-db2-live/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C300\",
                        \"name\": \"Db2 Live Corp\",
                        \"status\": \"ACTIVE\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.simulated").value(false))
            .andExpect(jsonPath("$.executed").value(true))
            .andExpect(jsonPath("$.readbackRows.length()").value(1))
            .andExpect(jsonPath("$.readbackRows[0].customer_id").value("C300"))
            .andExpect(jsonPath("$.warnings[0]").value("Mutation executed through connector: db2luw"));
    }

    @Test
    void updateExecutionRunsThroughDb2IConnectorSharedPath() throws Exception {
        seedUsers();
        seedDb2BackedEditor("editor:customer-db2i-live-update", "db2i-test-system", SystemType.DB2_I, "db2i-test-conn");
        createExternalCustomerTable("jdbc:h2:mem:runtimecrud-db2i;MODE=DB2;DB_CLOSE_DELAY=-1");
        insertExternalCustomerRow("jdbc:h2:mem:runtimecrud-db2i;MODE=DB2;DB_CLOSE_DELAY=-1", "C301", "Before Db2 i Corp", "ACTIVE");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-db2i-live-update/mutations/update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"matchCriteria\": {
                        \"customer_id\": \"C301\"
                      },
                      \"values\": {
                        \"name\": \"After Db2 i Corp\",
                        \"status\": \"SUSPENDED\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.executed").value(true))
            .andExpect(jsonPath("$.readbackRows.length()").value(1))
            .andExpect(jsonPath("$.readbackRows[0].customer_id").value("C301"))
            .andExpect(jsonPath("$.readbackRows[0].name").value("After Db2 i Corp"))
            .andExpect(jsonPath("$.warnings[0]").value("Mutation executed through connector: db2i"));
    }

    @Test
    void createAndUpdateRejectFieldsOutsideCallerVisibility() throws Exception {
        seedRestrictedFieldEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer-restricted/mutations/create/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C150\",
                        \"name\": \"Hidden Field Corp\",
                        \"secret_note\": \"classified\"
                      }
                    }
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/runtime/editors/editor:customer-restricted/mutations/update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"matchCriteria\": {
                        \"customer_id\": \"C150\",
                        \"secret_note\": \"classified\"
                      },
                      \"values\": {
                        \"name\": \"Changed\"
                      }
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void scopedWriteFieldCanBeMutatedWithoutBeingVisibleButIsNotEchoedBack() throws Exception {
        seedWriteOnlyFieldEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer-writeonly/mutations/create/execute")
                .with(user("editor-approver").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"customer_id\": \"C151\",
                        \"name\": \"Write Only Corp\",
                        \"secret_note\": \"classified\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.values.customer_id").value("C151"))
            .andExpect(jsonPath("$.values.name").value("Write Only Corp"))
            .andExpect(jsonPath("$.values.secret_note").doesNotExist())
            .andExpect(jsonPath("$.sqlPreview").value("insert into customer (customer_id, name, secret_note) values ('C151', 'Write Only Corp', '[REDACTED]')"));

        mockMvc.perform(post("/api/runtime/editors/editor:customer-writeonly/mutations/update/execute")
                .with(user("editor-approver").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"matchCriteria\": {
                        \"customer_id\": \"C151\"
                      },
                      \"values\": {
                        \"secret_note\": \"reclassified\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.values.secret_note").doesNotExist())
            .andExpect(jsonPath("$.sqlPreview").value("update customer set secret_note = '[REDACTED]' where customer_id = 'C151'"));
    }

    @Test
    void updateExecutionRequiresPrimaryKeyMatchCriteriaAndRejectsPrimaryKeyMutation() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"values\": {
                        \"status\": \"SUSPENDED\"
                      }
                    }
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"matchCriteria\": {
                        \"customer_id\": \"C100\"
                      },
                      \"values\": {
                        \"customer_id\": \"C101\"
                      }
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void deleteExecutionHonorsGuardRequirementsBeforeProducingPlan() throws Exception {
        seedEditorAllowingDelete();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer-delete/mutations/delete/execute")
                .with(user("editor-approver").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"matchCriteria\": {
                        \"customer_id\": \"C100\"
                      }
                    }
                    """))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/runtime/editors/editor:customer-delete/mutations/delete/execute")
                .with(user("editor-approver").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"confirmationProvided\": true,
                      \"approvalGranted\": true,
                      \"reason\": \"duplicate\",
                      \"matchCriteria\": {
                        \"customer_id\": \"C100\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sqlPreview").value("delete from customer where customer_id = 'C100'"))
            .andExpect(jsonPath("$.auditMessage").value(org.hamcrest.Matchers.containsString("reason=duplicate")));
    }

    @Test
    void bulkUpdateExecutionRequiresBulkEndpointSemantics() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"targetCount\": 5,
                      \"confirmationProvided\": true,
                      \"approvalGranted\": true,
                      \"reason\": \"campaign update\",
                      \"matchCriteria\": {
                        \"status\": \"ACTIVE\"
                      },
                      \"values\": {
                        \"status\": \"PROSPECT\"
                      }
                    }
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/bulk-update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"targetCount\": 5,
                      \"confirmationProvided\": true,
                      \"approvalGranted\": true,
                      \"reason\": \"campaign update\",
                      \"matchCriteria\": {
                        \"status\": \"ACTIVE\"
                      },
                      \"values\": {
                        \"status\": \"PROSPECT\"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mutationType").value("BULK_UPDATE"))
            .andExpect(jsonPath("$.execution.executionMode").value("SIMULATED"))
            .andExpect(jsonPath("$.warnings.length()").value(2))
            .andExpect(jsonPath("$.readback.attempted").value(false))
            .andExpect(jsonPath("$.readback.skippedReason").value("Mutation was not executed."));
    }

    @Test
    void bulkUpdateExecutionReturnsSampledReadbackRowsForLiveConnectorExecution() throws Exception {
        seedUsers();
        seedSqlServerBackedEditor("editor:customer-live-bulk", "sqlserver-test-system-bulk");
        createExternalCustomerTable("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1");
        insertExternalCustomerRow("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "C401", "Bulk One", "ACTIVE");
        insertExternalCustomerRow("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "C402", "Bulk Two", "ACTIVE");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-live-bulk/mutations/bulk-update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "targetCount": 2,
                      "confirmationProvided": true,
                      "approvalGranted": true,
                      "reason": "campaign update",
                      "matchCriteria": {
                        "status": "ACTIVE"
                      },
                      "values": {
                        "status": "PROSPECT"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.executed").value(true))
            .andExpect(jsonPath("$.targetCount").value(2))
            .andExpect(jsonPath("$.readback.attempted").value(true))
            .andExpect(jsonPath("$.readback.strategy").value("POST_MUTATION_SAMPLE"))
            .andExpect(jsonPath("$.readbackRows.length()").value(2))
            .andExpect(jsonPath("$.readbackRows[0].customer_id").value("C401"))
            .andExpect(jsonPath("$.readbackRows[0].status").value("PROSPECT"))
            .andExpect(jsonPath("$.readbackRows[1].customer_id").value("C402"))
            .andExpect(jsonPath("$.warnings").value(org.hamcrest.Matchers.hasItem("Bulk update match criteria were verified against 2 row(s) before execution.")));
    }

    @Test
    void bulkUpdateExecutionRejectsVerifiedTargetCountMismatchForLiveConnectorExecution() throws Exception {
        seedUsers();
        seedSqlServerBackedEditor("editor:customer-live-bulk", "sqlserver-test-system-bulk");
        createExternalCustomerTable("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1");
        insertExternalCustomerRow("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "C401", "Bulk One", "ACTIVE");
        insertExternalCustomerRow("jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "C402", "Bulk Two", "ACTIVE");

        mockMvc.perform(post("/api/runtime/editors/editor:customer-live-bulk/mutations/bulk-update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "targetCount": 5,
                      "confirmationProvided": true,
                      "approvalGranted": true,
                      "reason": "campaign update",
                      "matchCriteria": {
                        "status": "ACTIVE"
                      },
                      "values": {
                        "status": "PROSPECT"
                      }
                    }
                    """))
            .andExpect(status().isConflict());
    }

    @Test
    void bulkUpdateExecutionRejectsOversizedRequestsBeforePlanning() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/bulk-update/execute")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "targetCount": 501,
                      "confirmationProvided": true,
                      "approvalGranted": true,
                      "reason": "oversized",
                      "matchCriteria": {
                        "status": "ACTIVE"
                      },
                      "values": {
                        "status": "PROSPECT"
                      }
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    private void seedEditor() {
        metadataCatalogService.saveEditor(buildEditor("editor:customer", "erp.dbo", false));
    }

    private void seedEditorAllowingDelete() {
        metadataCatalogService.saveEditor(buildEditor("editor:customer-delete", "erp.dbo", true));
    }

    private void seedRestrictedFieldEditor() {
        metadataCatalogService.saveEditor(buildEditorWithSecretField(
            "editor:customer-restricted",
            "erp.dbo",
            List.of("approver"),
            List.of("approver")
        ));
    }

    private void seedWriteOnlyFieldEditor() {
        metadataCatalogService.saveEditor(buildEditorWithSecretField(
            "editor:customer-writeonly",
            "erp.dbo",
            List.of("security-auditor"),
            List.of("approver")
        ));
    }

    private void seedSqlServerBackedEditor(String editorId, String systemId) {
        metadataCatalogService.saveConnection(new ConnectionReference(
            "sqlserver-test-conn",
            "SQL Server Test Connection",
            null,
            "test",
            "jdbc-h2",
            "org.h2.Driver",
            "jdbc:h2:mem:runtimecrud-sqlserver;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
            Map.of(),
            Map.of("username", "sa", "password", "")
        ));
        metadataCatalogService.saveSystem(new SystemDefinition(
            systemId,
            "SQL Server Test System",
            SystemType.SQL_SERVER,
            "Runtime CRUD connector execution test",
            "sqlserver-test-conn",
            true
        ));
        metadataCatalogService.saveEditor(buildEditor(editorId, systemId, false));
    }

    private void seedBrokenSqlServerEditor(String editorId, String systemId) {
        metadataCatalogService.saveConnection(new ConnectionReference(
            "sqlserver-missing-driver-conn",
            "SQL Server Missing Driver Connection",
            null,
            "test",
            "jdbc-missing-driver",
            "com.microsoft.sqlserver.jdbc.SQLServerDriver",
            "jdbc:sqlserver://demo-host:1433;databaseName=erp",
            Map.of(),
            Map.of("username", "sa", "password", "demo")
        ));
        metadataCatalogService.saveSystem(new SystemDefinition(
            systemId,
            "SQL Server Demo Fallback System",
            SystemType.SQL_SERVER,
            "Runtime CRUD fallback test when the demo driver is unavailable",
            "sqlserver-missing-driver-conn",
            true
        ));
        metadataCatalogService.saveEditor(buildEditor(editorId, systemId, false));
    }

    private void seedDb2BackedEditor(String editorId, String systemId, SystemType systemType, String connectionId) {
        String jdbcUrl = switch (systemType) {
            case DB2_LUW -> "jdbc:h2:mem:runtimecrud-db2luw;MODE=DB2;DB_CLOSE_DELAY=-1";
            case DB2_I -> "jdbc:h2:mem:runtimecrud-db2i;MODE=DB2;DB_CLOSE_DELAY=-1";
            default -> throw new IllegalArgumentException("Unsupported Db2 system type for test seeding: " + systemType);
        };
        String systemName = systemType == SystemType.DB2_LUW ? "Db2 LUW Test System" : "Db2 for i Test System";

        metadataCatalogService.saveConnection(new ConnectionReference(
            connectionId,
            systemName + " Connection",
            null,
            "test",
            "jdbc-h2",
            "org.h2.Driver",
            jdbcUrl,
            Map.of(),
            Map.of("username", "sa", "password", "")
        ));
        metadataCatalogService.saveSystem(new SystemDefinition(
            systemId,
            systemName,
            systemType,
            "Runtime CRUD connector execution test",
            connectionId,
            true
        ));
        metadataCatalogService.saveEditor(buildEditor(editorId, systemId, false));
    }

    private EditorDefinition buildEditor(String id, String systemId, boolean allowDelete) {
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
            allowDelete,
            true,
            new AuditPolicy(true, true, true, true, true),
            "PER_OBJECT",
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

    private EditorDefinition buildEditorWithSecretField(String id, String systemId, List<String> visibleToRoles, List<String> editableByRoles) {
        EditorDefinition baseEditor = buildEditor(id, systemId, false);
        return new EditorDefinition(
            baseEditor.id(),
            baseEditor.name(),
            baseEditor.systemId(),
            baseEditor.baseObject(),
            baseEditor.objectType(),
            baseEditor.primaryKeyFields(),
            baseEditor.defaultSortFields(),
            baseEditor.defaultFilters(),
            baseEditor.allowCreate(),
            baseEditor.allowUpdate(),
            baseEditor.allowDelete(),
            baseEditor.allowBulkUpdate(),
            baseEditor.auditPolicy(),
            baseEditor.transactionPolicy(),
            List.of(
                baseEditor.fields().get(0),
                baseEditor.fields().get(1),
                baseEditor.fields().get(2),
                new FieldDefinition(
                    "secret_note",
                    "secret_note",
                    "Secret Note",
                    "secret_note",
                    "varchar",
                    true,
                    false,
                    false,
                    false,
                    false,
                    WidgetType.TEXT,
                    List.of(),
                    visibleToRoles,
                    editableByRoles
                )
            ),
            baseEditor.relationships(),
            baseEditor.actions(),
            baseEditor.allowedRoles()
        );
    }

    private void seedUsers() {
        identityAdminService.saveUser(new DirectoryUser(
            "user-500",
            "editor-operator",
            "Editor Operator",
            "editor@example.com",
            List.of(),
            List.of("editor-user"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-501",
            "editor-approver",
            "Editor Approver",
            "approver@example.com",
            List.of(),
            List.of("editor-user", "approver"),
            true
        ));
    }

    private void createExternalCustomerTable(String jdbcUrl) throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("drop table if exists customer");
            statement.execute("create table customer (customer_id varchar(50) primary key, name varchar(255) not null, status varchar(50))");
        }
    }

    private void insertExternalCustomerRow(String jdbcUrl, String customerId, String name, String status) throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute(
                "insert into customer (customer_id, name, status) values ('"
                    + customerId + "', '"
                    + name + "', '"
                    + status + "')"
            );
        }
    }
}
