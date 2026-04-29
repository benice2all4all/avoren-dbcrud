package com.avoren.metadata.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.batch.BatchAutoConfiguration"
})
@AutoConfigureMockMvc
class MetadataAdminControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogEndpointReturnsOkForAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/api/admin/metadata/catalog")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.systems").isArray())
            .andExpect(jsonPath("$.editors").isArray());
    }

    @Test
    void createSystemPersistsInMemoryCatalog() throws Exception {
        String payload = """
            {
              \"id\": \"erp-prod\",
              \"name\": \"ERP Prod\",
              \"type\": \"SQL_SERVER\",
              \"description\": \"Primary ERP database\",
              \"connectionRefId\": \"erp-prod-conn\",
              \"enabled\": true
            }
            """;

        mockMvc.perform(post("/api/admin/metadata/systems")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("erp-prod"))
            .andExpect(jsonPath("$.type").value("SQL_SERVER"));

        mockMvc.perform(get("/api/admin/metadata/systems")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("erp-prod"));
    }

    @Test
    void updateMetadataSurfacesPreservePathIdentifiers() throws Exception {
        mockMvc.perform(post("/api/admin/metadata/systems")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"erp-prod\",
                      \"name\": \"ERP Prod\",
                      \"type\": \"SQL_SERVER\",
                      \"description\": \"Primary ERP database\",
                      \"connectionRefId\": \"erp-prod-conn\",
                      \"enabled\": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/metadata/systems/erp-prod")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"ignored-system-id\",
                      \"name\": \"ERP Prod Updated\",
                      \"type\": \"SQL_SERVER\",
                      \"description\": \"Updated ERP database\",
                      \"connectionRefId\": \"erp-prod-conn-v2\",
                      \"enabled\": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("erp-prod"))
            .andExpect(jsonPath("$.name").value("ERP Prod Updated"))
            .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/admin/metadata/connections")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"erp-prod-conn\",
                      \"name\": \"ERP Prod Connection\",
                      \"secretKey\": \"secret/erp-prod\",
                      \"environment\": \"prod\",
                      \"driverType\": \"sqlserver\",
                      \"driverClassName\": \"com.microsoft.sqlserver.jdbc.SQLServerDriver\",
                      \"jdbcUrl\": \"jdbc:sqlserver://sql-01.internal:1433;databaseName=ERP\",
                      \"options\": {},
                      \"parameters\": {}
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/metadata/connections/erp-prod-conn")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"ignored-connection-id\",
                      \"name\": \"ERP Prod Connection Updated\",
                      \"secretKey\": \"secret/erp-prod-v2\",
                      \"environment\": \"stage\",
                      \"driverType\": \"sqlserver\",
                      \"driverClassName\": \"com.microsoft.sqlserver.jdbc.SQLServerDriver\",
                      \"jdbcUrl\": \"jdbc:sqlserver://sql-02.internal:1433;databaseName=ERP\",
                      \"options\": {\"encrypt\": true},
                      \"parameters\": {\"applicationName\": \"admin-shell\"}
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("erp-prod-conn"))
            .andExpect(jsonPath("$.name").value("ERP Prod Connection Updated"))
            .andExpect(jsonPath("$.environment").value("stage"));

        mockMvc.perform(post("/api/admin/metadata/roles")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"editor\",
                      \"name\": \"Editor\",
                      \"description\": \"Can edit customer records\",
                      \"sourceType\": \"PLATFORM\",
                      \"externalGroupNames\": [\"APP_EDITORS\"],
                      \"permissionRules\": []
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/metadata/roles/editor")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"ignored-role-id\",
                      \"name\": \"Editor Updated\",
                      \"description\": \"Can edit and approve customer records\",
                      \"sourceType\": \"PLATFORM\",
                      \"externalGroupNames\": [\"APP_EDITORS\", \"APP_APPROVERS\"],
                      \"permissionRules\": []
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor"))
            .andExpect(jsonPath("$.name").value("Editor Updated"))
            .andExpect(jsonPath("$.externalGroupNames[1]").value("APP_APPROVERS"));
    }

    @Test
    void editorAndProfileDefinitionsCanBeCreatedFetchedAndUpdated() throws Exception {
        mockMvc.perform(post("/api/admin/metadata/editors")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "editor:customer",
                      "name": "Customer Console",
                      "systemId": "erp-prod",
                      "baseObject": "customer",
                      "objectType": "TABLE",
                      "primaryKeyFields": ["id"],
                      "defaultSortFields": ["display_name"],
                      "defaultFilters": {"status_id": 1},
                      "allowCreate": true,
                      "allowUpdate": true,
                      "allowDelete": false,
                      "allowBulkUpdate": true,
                      "auditPolicy": {
                        "enabled": true,
                        "captureBefore": false,
                        "captureAfter": true,
                        "captureDiff": true,
                        "retainReadback": true
                      },
                      "transactionPolicy": "PER_OBJECT",
                      "fields": [],
                      "relationships": [],
                      "actions": [],
                      "allowedRoles": ["editor"]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("editor:customer"));

        mockMvc.perform(put("/api/admin/metadata/editors/editor:customer")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-editor-id",
                      "name": "Customer Console Updated",
                      "systemId": "erp-prod",
                      "baseObject": "customer",
                      "objectType": "TABLE",
                      "primaryKeyFields": ["id"],
                      "defaultSortFields": ["display_name", "customer_number"],
                      "defaultFilters": {"status_id": 2},
                      "allowCreate": true,
                      "allowUpdate": true,
                      "allowDelete": true,
                      "allowBulkUpdate": true,
                      "auditPolicy": {
                        "enabled": true,
                        "captureBefore": true,
                        "captureAfter": true,
                        "captureDiff": true,
                        "retainReadback": true
                      },
                      "transactionPolicy": "PER_RECORD",
                      "fields": [],
                      "relationships": [],
                      "actions": [],
                      "allowedRoles": ["editor", "admin"]
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor:customer"))
            .andExpect(jsonPath("$.name").value("Customer Console Updated"))
            .andExpect(jsonPath("$.allowDelete").value(true))
            .andExpect(jsonPath("$.allowedRoles[1]").value("admin"));

        mockMvc.perform(get("/api/admin/metadata/editors/editor:customer")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor:customer"))
            .andExpect(jsonPath("$.transactionPolicy").value("PER_RECORD"));

        mockMvc.perform(post("/api/admin/metadata/profiles")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "profile:customer:operations",
                      "editorId": "editor:customer",
                      "profileName": "operations",
                      "title": "Customer Operations",
                      "description": "Primary operations workspace",
                      "layout": {"layoutType": "two-column"},
                      "fieldOverrides": {},
                      "actionOverrides": {},
                      "warnings": ["Approval required for lifecycle changes"],
                      "tabs": ["details", "audit"],
                      "relatedPanels": ["history"]
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("profile:customer:operations"));

        mockMvc.perform(put("/api/admin/metadata/profiles/profile:customer:operations")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-profile-id",
                      "editorId": "editor:customer",
                      "profileName": "operations",
                      "title": "Customer Operations Updated",
                      "description": "Updated workspace",
                      "layout": {"layoutType": "three-column"},
                      "fieldOverrides": {"status_id": {"highlight": "warning"}},
                      "actionOverrides": {"save": {"placement": "header"}},
                      "warnings": ["Approval required", "Readback enabled"],
                      "tabs": ["details", "audit", "orders"],
                      "relatedPanels": ["history", "identity"]
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("profile:customer:operations"))
            .andExpect(jsonPath("$.title").value("Customer Operations Updated"))
            .andExpect(jsonPath("$.tabs[2]").value("orders"));

        mockMvc.perform(get("/api/admin/metadata/profiles/profile:customer:operations")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("profile:customer:operations"))
            .andExpect(jsonPath("$.layout.layoutType").value("three-column"));
    }

    @Test
    void registryBrowserAggregatesMetadataAndSchemaInventory() throws Exception {
        String connectionPayload = """
            {
              \"id\": \"erp-prod-conn\",
              \"name\": \"ERP Prod Connection\",
              \"secretKey\": \"secret/erp-prod\",
              \"environment\": \"prod\",
              \"driverType\": \"sqlserver\",
              \"driverClassName\": \"com.microsoft.sqlserver.jdbc.SQLServerDriver\",
              \"jdbcUrl\": \"jdbc:sqlserver://sql-01.internal:1433;databaseName=ERP\",
              \"options\": {},
              \"parameters\": {}
            }
            """;

        String systemPayload = """
            {
              \"id\": \"erp-prod\",
              \"name\": \"ERP Prod\",
              \"type\": \"SQL_SERVER\",
              \"description\": \"Primary ERP database\",
              \"connectionRefId\": \"erp-prod-conn\",
              \"enabled\": true
            }
            """;

        String serverPayload = """
            {
              \"id\": \"sql-01\",
              \"name\": \"SQL Server 01\",
              \"host\": \"sql-01.internal\",
              \"port\": 1433,
              \"description\": \"Primary SQL Server\",
              \"connectionRefId\": \"erp-prod-conn\",
              \"enabled\": true
            }
            """;

        String databasePayload = """
            {
              \"id\": \"erp\",
              \"serverId\": \"sql-01\",
              \"name\": \"ERP\",
              \"description\": \"ERP database\",
              \"enabled\": true
            }
            """;

        String schemaPayload = """
            {
              \"id\": \"erp:dbo\",
              \"databaseId\": \"erp\",
              \"name\": \"dbo\",
              \"nativeName\": \"dbo\",
              \"description\": \"Default schema\",
              \"enabled\": true
            }
            """;

        String objectPayload = """
            {
              \"id\": \"erp:dbo:customer\",
              \"schemaId\": \"erp:dbo\",
              \"name\": \"customer\",
              \"type\": \"TABLE\",
              \"description\": \"Customer master\",
              \"columns\": [
                {
                  \"id\": \"customer:id\",
                  \"name\": \"id\",
                  \"nativeType\": \"INT\",
                  \"length\": 10,
                  \"scale\": 0,
                  \"nullable\": false,
                  \"primaryKey\": true,
                  \"foreignKey\": false,
                  \"defaultValue\": null
                }
              ],
              \"generateDefaultEditor\": true,
              \"enabled\": true
            }
            """;

        mockMvc.perform(post("/api/admin/metadata/connections")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(connectionPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/metadata/systems")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(systemPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/servers")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(serverPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/databases")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(databasePayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/schemas")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(schemaPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/objects")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/admin/metadata/registry-browser")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.counts.systems", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.counts.connections", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.counts.servers", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.counts.databases", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.counts.schemas", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.counts.dataObjects", greaterThanOrEqualTo(1)))
            .andExpect(jsonPath("$.systems[*].id", hasItem("erp-prod")))
            .andExpect(jsonPath("$.connections[*].id", hasItem("erp-prod-conn")))
            .andExpect(jsonPath("$.servers[*].id", hasItem("sql-01")))
            .andExpect(jsonPath("$.dataObjects[*].id", hasItem("erp:dbo:customer")));
    }
}
