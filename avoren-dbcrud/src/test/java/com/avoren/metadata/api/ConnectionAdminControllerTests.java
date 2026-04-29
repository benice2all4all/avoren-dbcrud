package com.avoren.metadata.api;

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
class ConnectionAdminControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void connectionManagerCanLoadConnectionPageData() throws Exception {
        mockMvc.perform(get("/api/admin/connections")
                .with(user("conn-manager").roles("CONNECTION_MANAGER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.canManageConnections").value(true))
            .andExpect(jsonPath("$.drivers").isArray())
            .andExpect(jsonPath("$.connections").isArray());
    }

    @Test
    void plainUserCannotAccessConnectionAdminPageData() throws Exception {
        mockMvc.perform(get("/api/admin/connections")
                .with(user("plain-user").roles("USER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void connectionManagerCanTestCreateAndUpdatePersistentConnectionDraft() throws Exception {
        String payload = """
            {
              "id": "test-h2-connection",
              "name": "Test H2 Connection",
              "environment": "test",
              "driverType": "sqlserver",
              "driverClassName": "org.h2.Driver",
              "host": "localhost",
              "port": 9092,
              "databaseName": "conn_api_test",
              "jdbcUrl": "jdbc:h2:mem:conn_api_test;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
              "username": "sa",
              "password": "",
              "secretKey": "secret/test/h2",
              "allowedRoles": ["editor_builder", "customer-admin"],
              "notes": "Used in controller tests",
              "validationQuery": "select 1",
              "enabled": true
            }
            """;

        mockMvc.perform(post("/api/admin/connections/test")
                .with(user("conn-manager").roles("CONNECTION_MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.driverInstalled").value(true));

        mockMvc.perform(post("/api/admin/connections")
                .with(user("conn-manager").roles("CONNECTION_MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("test-h2-connection"))
            .andExpect(jsonPath("$.allowedRoles[0]").value("editor_builder"))
            .andExpect(jsonPath("$.host").value("localhost"));

        mockMvc.perform(get("/api/admin/connections/test-h2-connection")
                .with(user("conn-manager").roles("CONNECTION_MANAGER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.jdbcUrl").value("jdbc:h2:mem:conn_api_test;MODE=MSSQLServer;DB_CLOSE_DELAY=-1"))
            .andExpect(jsonPath("$.notes").value("Used in controller tests"));

        mockMvc.perform(put("/api/admin/connections/test-h2-connection")
                .with(user("conn-manager").roles("CONNECTION_MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "ignored-id",
                      "name": "Test H2 Connection Updated",
                      "environment": "stage",
                      "driverType": "sqlserver",
                      "driverClassName": "org.h2.Driver",
                      "host": "localhost",
                      "port": 9093,
                      "databaseName": "conn_api_test_updated",
                      "jdbcUrl": "jdbc:h2:mem:conn_api_test_updated;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                      "username": "sa",
                      "password": "",
                      "allowedRoles": ["connection_manager"],
                      "notes": "Updated in controller tests",
                      "validationQuery": "select 1",
                      "enabled": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("test-h2-connection"))
            .andExpect(jsonPath("$.name").value("Test H2 Connection Updated"))
            .andExpect(jsonPath("$.port").value(9093))
            .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void saveAllowsInactiveConnectionWhenConnectivityCheckFails() throws Exception {
        mockMvc.perform(post("/api/admin/connections")
                .with(user("conn-manager").roles("CONNECTION_MANAGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "bad-connection",
                      "name": "Bad Connection",
                      "environment": "test",
                      "driverType": "db2luw",
                      "host": "db2.internal",
                      "port": 50000,
                      "databaseName": "ERP",
                      "username": "db2inst1",
                      "password": "wrong",
                      "validationQuery": "select 1 from sysibm.sysdummy1"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value("bad-connection"))
            .andExpect(jsonPath("$.options.lastTestSuccessful").value(false));
    }
}
