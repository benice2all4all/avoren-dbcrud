package com.avoren.ddl.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class DdlFoundationControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createServerAndReadInventory() throws Exception {
        String serverPayload = """
            {
              \"id\": \"sql-01\",
              \"name\": \"SQL Server 01\",
              \"host\": \"sql-01.internal\",
              \"port\": 1433,
              \"description\": \"Primary SQL Server\",
              \"connectionRefId\": \"sql-01-conn\",
              \"enabled\": true
            }
            """;

        mockMvc.perform(post("/api/admin/schema/servers")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(serverPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("sql-01"));

        mockMvc.perform(get("/api/admin/schema/inventory")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.servers[0].id").value("sql-01"));
    }

    @Test
    void schemaInventorySurfacesCanBeFetchedAndUpdated() throws Exception {
        mockMvc.perform(post("/api/admin/schema/servers")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "sql-01",
                      "name": "SQL Server 01",
                      "host": "sql-01.internal",
                      "port": 1433,
                      "description": "Primary SQL Server",
                      "connectionRefId": "sql-01-conn",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("sql-01"));

        mockMvc.perform(put("/api/admin/schema/servers/sql-01")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-server-id",
                      "name": "SQL Server 01 Updated",
                      "host": "sql-01b.internal",
                      "port": 1444,
                      "description": "Updated SQL Server",
                      "connectionRefId": "sql-01-conn-v2",
                      "enabled": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("sql-01"))
            .andExpect(jsonPath("$.host").value("sql-01b.internal"))
            .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/api/admin/schema/servers/sql-01")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("SQL Server 01 Updated"));

        mockMvc.perform(post("/api/admin/schema/databases")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp",
                      "serverId": "sql-01",
                      "name": "ERP",
                      "description": "ERP database",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/schema/databases/erp")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-database-id",
                      "serverId": "sql-01",
                      "name": "ERP Updated",
                      "description": "ERP database updated",
                      "enabled": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("erp"))
            .andExpect(jsonPath("$.name").value("ERP Updated"));

        mockMvc.perform(get("/api/admin/schema/databases/erp")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.description").value("ERP database updated"));

        mockMvc.perform(post("/api/admin/schema/schemas")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp:dbo",
                      "databaseId": "erp",
                      "name": "dbo",
                      "nativeName": "dbo",
                      "description": "Default schema",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/schema/schemas/erp:dbo")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-schema-id",
                      "databaseId": "erp",
                      "name": "dbo",
                      "nativeName": "dbo_live",
                      "description": "Operational schema",
                      "enabled": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("erp:dbo"))
            .andExpect(jsonPath("$.nativeName").value("dbo_live"));

        mockMvc.perform(get("/api/admin/schema/schemas/erp:dbo")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/admin/schema/objects")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp:dbo:customer",
                      "schemaId": "erp:dbo",
                      "name": "customer",
                      "type": "TABLE",
                      "description": "Customer master",
                      "columns": [
                        {
                          "id": "customer:id",
                          "name": "id",
                          "nativeType": "INT",
                          "length": 10,
                          "scale": 0,
                          "nullable": false,
                          "primaryKey": true,
                          "foreignKey": false,
                          "defaultValue": null
                        }
                      ],
                      "generateDefaultEditor": true,
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("erp:dbo:customer"));

        mockMvc.perform(put("/api/admin/schema/objects/erp:dbo:customer")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-object-id",
                      "schemaId": "erp:dbo",
                      "name": "customer",
                      "type": "TABLE",
                      "description": "Customer master updated",
                      "columns": [
                        {
                          "id": "customer:id",
                          "name": "id",
                          "nativeType": "INT",
                          "length": 10,
                          "scale": 0,
                          "nullable": false,
                          "primaryKey": true,
                          "foreignKey": false,
                          "defaultValue": null
                        },
                        {
                          "id": "customer:display_name",
                          "name": "display_name",
                          "nativeType": "VARCHAR",
                          "length": 120,
                          "scale": 0,
                          "nullable": false,
                          "primaryKey": false,
                          "foreignKey": false,
                          "defaultValue": null
                        }
                      ],
                      "generateDefaultEditor": false,
                      "enabled": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("erp:dbo:customer"))
            .andExpect(jsonPath("$.description").value("Customer master updated"))
            .andExpect(jsonPath("$.columns[1].name").value("display_name"));

        mockMvc.perform(get("/api/admin/schema/objects/erp:dbo:customer")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.generateDefaultEditor").value(false))
            .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void relationshipApiSupportsCreateAndUpdate() throws Exception {
        mockMvc.perform(post("/api/admin/schema/servers")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "sql-01",
                      "name": "SQL Server 01",
                      "host": "sql-01.internal",
                      "port": 1433,
                      "description": "Primary SQL Server",
                      "connectionRefId": "sql-01-conn",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/databases")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp",
                      "serverId": "sql-01",
                      "name": "ERP",
                      "description": "ERP database",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/schemas")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp:dbo",
                      "databaseId": "erp",
                      "name": "dbo",
                      "nativeName": "dbo",
                      "description": "Default schema",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/objects")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp:dbo:customer",
                      "schemaId": "erp:dbo",
                      "name": "customer",
                      "type": "TABLE",
                      "description": "Customer master",
                      "columns": [
                        {
                          "id": "customer:id",
                          "name": "id",
                          "nativeType": "INT",
                          "length": 10,
                          "scale": 0,
                          "nullable": false,
                          "primaryKey": true,
                          "foreignKey": false,
                          "defaultValue": null
                        }
                      ],
                      "generateDefaultEditor": true,
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/objects")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp:dbo:order",
                      "schemaId": "erp:dbo",
                      "name": "order",
                      "type": "TABLE",
                      "description": "Order header",
                      "columns": [
                        {
                          "id": "order:id",
                          "name": "id",
                          "nativeType": "INT",
                          "length": 10,
                          "scale": 0,
                          "nullable": false,
                          "primaryKey": true,
                          "foreignKey": false,
                          "defaultValue": null
                        },
                        {
                          "id": "order:customer_id",
                          "name": "customer_id",
                          "nativeType": "INT",
                          "length": 10,
                          "scale": 0,
                          "nullable": false,
                          "primaryKey": false,
                          "foreignKey": true,
                          "defaultValue": null
                        }
                      ],
                      "generateDefaultEditor": true,
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/schema/relationships")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "erp:dbo:order->erp:dbo:customer:customer_id",
                      "sourceObjectId": "erp:dbo:order",
                      "sourceColumn": "customer_id",
                      "targetObjectId": "erp:dbo:customer",
                      "targetColumn": "id",
                      "relationshipType": "MANY_TO_ONE",
                      "inferred": false,
                      "expression": "order.customer_id = customer.id",
                      "notes": "Created from admin shell",
                      "enabled": true
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("erp:dbo:order->erp:dbo:customer:customer_id"))
            .andExpect(jsonPath("$.notes").value("Created from admin shell"));

        mockMvc.perform(get("/api/admin/schema/relationships/erp:dbo:order->erp:dbo:customer:customer_id")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.relationshipType").value("MANY_TO_ONE"));

        mockMvc.perform(put("/api/admin/schema/relationships/erp:dbo:order->erp:dbo:customer:customer_id")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-id",
                      "sourceObjectId": "erp:dbo:order",
                      "sourceColumn": "customer_id",
                      "targetObjectId": "erp:dbo:customer",
                      "targetColumn": "id",
                      "relationshipType": "ONE_TO_ONE",
                      "inferred": false,
                      "expression": "order.customer_id = customer.id",
                      "notes": "Updated from relationship builder",
                      "enabled": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("erp:dbo:order->erp:dbo:customer:customer_id"))
            .andExpect(jsonPath("$.relationshipType").value("ONE_TO_ONE"))
            .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/api/admin/schema/relationships")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].notes").value("Updated from relationship builder"));
    }

    @Test
    void ddlImportCreatesTrackedJob() throws Exception {
        String ddlPayload = """
            {
              \"id\": \"ddl-run-001\",
              \"serverId\": \"sql-01\",
              \"databaseId\": \"erp\",
              \"schemaName\": \"dbo\",
              \"sourceType\": \"sqlserver\",
              \"ddlText\": \"CREATE TABLE dbo.customer (id INT); CREATE TABLE dbo.orders (id INT, customer_id INT); CREATE VIEW dbo.customer_v AS SELECT id FROM dbo.customer;\",
              \"autoGenerateEditors\": true
            }
            """;

        mockMvc.perform(post("/api/admin/ddl-imports")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(ddlPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("ddl-run-001"))
            .andExpect(jsonPath("$.detectedTableCount").value(2))
            .andExpect(jsonPath("$.detectedViewCount").value(1));

        mockMvc.perform(get("/api/admin/ddl-imports")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("ddl-run-001"));

        mockMvc.perform(get("/api/admin/schema/relationships/inferred")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].sourceColumn").value("customer_id"))
            .andExpect(jsonPath("$[0].relationshipType").value("MANY_TO_ONE"));

        mockMvc.perform(get("/api/admin/metadata/editor-recommendations/ddl-run-001:dbo:customer")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.baseObject").value("customer"))
            .andExpect(jsonPath("$.fields[0].widgetType").value("NUMBER"));

        mockMvc.perform(post("/api/admin/metadata/editor-recommendations/ddl-run-001:dbo:customer/accept")
                .with(user("admin").roles("ADMIN"))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor:ddl-run-001:dbo:customer"));

        mockMvc.perform(get("/api/admin/metadata/editors")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("editor:ddl-run-001:dbo:customer"));

        mockMvc.perform(get("/api/admin/editors/registry")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].editorKey").value("erp.dbo.customer.maintenance"));

        mockMvc.perform(get("/api/admin/metadata/profile-recommendations/editor:ddl-run-001:dbo:customer")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profileName").value("default-maintenance"));

        mockMvc.perform(post("/api/admin/metadata/profile-recommendations/editor:ddl-run-001:dbo:customer/accept")
                .with(user("admin").roles("ADMIN"))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("profile:editor:ddl-run-001:dbo:customer:default"));

        mockMvc.perform(get("/api/admin/profiles/registry")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].profileKey").value("editor.ddl-run-001.dbo.customer.default-maintenance"));
    }
}
