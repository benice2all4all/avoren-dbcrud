package com.avoren.identity.api;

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
class IdentityAdminControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createUserAndAdGroupMapping() throws Exception {
        String userPayload = """
            {
              \"id\": \"user-001\",
              \"username\": \"jdoe\",
              \"displayName\": \"Jane Doe\",
              \"email\": \"jdoe@example.com\",
              \"adGroups\": [\"APP_EDITORS\"],
              \"localRoles\": [\"editor\"],
              \"enabled\": true
            }
            """;

        String mappingPayload = """
            {
              \"id\": \"map-001\",
              \"adGroup\": \"APP_EDITORS\",
              \"roleId\": \"editor\",
              \"enabled\": true,
              \"notes\": \"Default editor role\"
            }
            """;

        mockMvc.perform(post("/api/admin/identity/users")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.username").value("jdoe"));

        mockMvc.perform(post("/api/admin/identity/ad-group-mappings")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mappingPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.adGroup").value("APP_EDITORS"));

        mockMvc.perform(get("/api/admin/identity/users")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].username").value("jdoe"));

        mockMvc.perform(get("/api/admin/identity/ad-group-mappings")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].roleId").value("editor"));
    }

    @Test
    void updateIdentitySurfacesPreservePathIdentifiers() throws Exception {
        mockMvc.perform(post("/api/admin/identity/users")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"user-001\",
                      \"username\": \"jdoe\",
                      \"displayName\": \"Jane Doe\",
                      \"email\": \"jdoe@example.com\",
                      \"adGroups\": [\"APP_EDITORS\"],
                      \"localRoles\": [\"editor\"],
                      \"enabled\": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/identity/users/user-001")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"ignored-user-id\",
                      \"username\": \"jdoe\",
                      \"displayName\": \"Jane Doe Updated\",
                      \"email\": \"jane.doe@example.com\",
                      \"adGroups\": [\"APP_EDITORS\", \"APP_APPROVERS\"],
                      \"localRoles\": [\"editor\", \"approver\"],
                      \"enabled\": false
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("user-001"))
            .andExpect(jsonPath("$.displayName").value("Jane Doe Updated"))
            .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/admin/identity/ad-group-mappings")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"map-001\",
                      \"adGroup\": \"APP_EDITORS\",
                      \"roleId\": \"editor\",
                      \"enabled\": true,
                      \"notes\": \"Default editor role\"
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(put("/api/admin/identity/ad-group-mappings/map-001")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"ignored-mapping-id\",
                      \"adGroup\": \"APP_APPROVERS\",
                      \"roleId\": \"approver\",
                      \"enabled\": false,
                      \"notes\": \"Temporarily disabled while approvals are redesigned\"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("map-001"))
            .andExpect(jsonPath("$.adGroup").value("APP_APPROVERS"))
            .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void accessExplanationBreaksDownLocalMappedAndMetadataRoleSources() throws Exception {
        mockMvc.perform(post("/api/admin/metadata/roles")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"editor\",
                      \"name\": \"Editor\",
                      \"description\": \"Can edit customer records\",
                      \"sourceType\": \"ACTIVE_DIRECTORY\",
                      \"externalGroupNames\": [\"APP_EDITORS\"],
                      \"permissionRules\": []
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/identity/users")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"user-001\",
                      \"username\": \"jdoe\",
                      \"displayName\": \"Jane Doe\",
                      \"email\": \"jdoe@example.com\",
                      \"adGroups\": [\"APP_EDITORS\"],
                      \"localRoles\": [\"editor\", \"approver\"],
                      \"enabled\": true
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/identity/ad-group-mappings")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      \"id\": \"map-001\",
                      \"adGroup\": \"APP_EDITORS\",
                      \"roleId\": \"editor\",
                      \"enabled\": true,
                      \"notes\": \"Default editor role\"
                    }
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/admin/identity/users/jdoe/access-explanation")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("jdoe"))
            .andExpect(jsonPath("$.effectiveRoles[0]").value("approver"))
            .andExpect(jsonPath("$.effectiveRoles[1]").value("editor"))
            .andExpect(jsonPath("$.localRoleCount").value(2))
            .andExpect(jsonPath("$.mappingMatchCount").value(1))
            .andExpect(jsonPath("$.metadataRoleMatchCount").value(1))
            .andExpect(jsonPath("$.roleExplanations[1].roleId").value("editor"))
            .andExpect(jsonPath("$.roleExplanations[1].evidenceCount").value(3))
            .andExpect(jsonPath("$.roleExplanations[1].evidence[0].sourceType").value("LOCAL_ROLE"))
            .andExpect(jsonPath("$.roleExplanations[1].evidence[1].sourceType").value("AD_GROUP_MAPPING"))
            .andExpect(jsonPath("$.roleExplanations[1].evidence[2].sourceType").value("METADATA_ROLE_EXTERNAL_GROUP"));
    }

    @Test
    void directoryBrowserAggregatesUsersGroupsMappingsAndRoles() throws Exception {
        String rolePayload = """
            {
              \"id\": \"editor\",
              \"name\": \"Editor\",
              \"description\": \"Can edit customer records\",
              \"sourceType\": \"PLATFORM\",
              \"externalGroupNames\": [\"APP_EDITORS\"],
              \"permissionRules\": []
            }
            """;

        String userPayload = """
            {
              \"id\": \"user-001\",
              \"username\": \"jdoe\",
              \"displayName\": \"Jane Doe\",
              \"email\": \"jdoe@example.com\",
              \"adGroups\": [\"APP_EDITORS\", \"APP_REPORTS\"],
              \"localRoles\": [\"approver\"],
              \"enabled\": true
            }
            """;

        String mappingPayload = """
            {
              \"id\": \"map-001\",
              \"adGroup\": \"APP_EDITORS\",
              \"roleId\": \"editor\",
              \"enabled\": true,
              \"notes\": \"Default editor role\"
            }
            """;

        mockMvc.perform(post("/api/admin/metadata/roles")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(rolePayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/identity/users")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(userPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/identity/ad-group-mappings")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mappingPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/admin/identity/directory-browser")
                .with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.counts.users").value(1))
            .andExpect(jsonPath("$.counts.activeUsers").value(1))
            .andExpect(jsonPath("$.counts.groups").value(2))
            .andExpect(jsonPath("$.counts.mappings").value(1))
            .andExpect(jsonPath("$.counts.roles").value(1))
            .andExpect(jsonPath("$.users[0].username").value("jdoe"))
            .andExpect(jsonPath("$.users[0].mappedRoles[0]").value("editor"))
            .andExpect(jsonPath("$.users[0].externalGroupRoles[0]").value("editor"))
            .andExpect(jsonPath("$.users[0].effectiveRoles[0]").value("approver"))
            .andExpect(jsonPath("$.users[0].effectiveRoles[1]").value("editor"))
            .andExpect(jsonPath("$.groups[0].name").value("APP_EDITORS"))
            .andExpect(jsonPath("$.groups[0].memberCount").value(1))
            .andExpect(jsonPath("$.mappings[0].matchedUserCount").value(1))
            .andExpect(jsonPath("$.roles[0].id").value("editor"))
            .andExpect(jsonPath("$.roles[0].totalUserCount").value(1));
    }
}
