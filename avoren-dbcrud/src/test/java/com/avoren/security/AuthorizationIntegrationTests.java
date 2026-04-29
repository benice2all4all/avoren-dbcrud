package com.avoren.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.avoren.generator.service.GeneratorService;
import com.avoren.identity.service.IdentityAdminService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.GeneratorDefinition;
import com.avoren.metadata.GeneratorExecutionPlan;
import com.avoren.metadata.GeneratorInputDefinition;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.GeneratorMode;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.WidgetType;

@SpringBootTest(properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.batch.BatchAutoConfiguration"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthorizationIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IdentityAdminService identityAdminService;

    @Autowired
    private GeneratorService generatorService;

    @Autowired
    private MetadataCatalogService metadataCatalogService;

    @Test
    void adminApiRejectsAuthenticatedUserWithoutAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/metadata/catalog")
                .with(user("basic-user").roles("USER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void platformAdminLocalRoleCanAccessAdminApi() throws Exception {
        identityAdminService.saveUser(new DirectoryUser(
            "user-100",
            "platform-admin-user",
            "Platform Admin",
            "platform-admin@example.com",
            List.of(),
            List.of("platform-admin"),
            true
        ));

        mockMvc.perform(get("/api/admin/metadata/catalog")
                .with(user("platform-admin-user").roles("USER")))
            .andExpect(status().isOk());
    }

    @Test
    void generatorPlanHonorsAllowedRolesAtServiceLayer() {
        generatorService.saveGenerator(new GeneratorDefinition(
            "gen-secure",
            "secure-seed",
            "Secure Seed",
            "erp.dbo",
            "customer",
            GeneratorMode.PARAMETERIZED_SQL,
            List.of(new GeneratorInputDefinition("customerId", "Customer ID", "string", true, "C100", null)),
            "insert into customer (customer_id) values ('{{customerId}}')",
            true,
            true,
            List.of("generator-admin"),
            Map.of(),
            "Secured test generator"
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-200",
            "generator-operator",
            "Generator Operator",
            "generator@example.com",
            List.of(),
            List.of("generator-admin"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-201",
            "viewer-user",
            "Viewer User",
            "viewer@example.com",
            List.of(),
            List.of("viewer"),
            true
        ));

        GeneratorExecutionPlan plan = generatorService.plan(
            "gen-secure",
            Map.of("customerId", "C777"),
            new TestingAuthenticationToken("generator-operator", "n/a", "ROLE_USER")
        );

        assertThat(plan).isNotNull();
        assertThat(plan.previewText()).isEqualTo("insert into customer (customer_id) values ('C777')");

        assertThatThrownBy(() -> generatorService.plan(
            "gen-secure",
            Map.of("customerId", "C888"),
            new TestingAuthenticationToken("viewer-user", "n/a", "ROLE_USER")
        )).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void runtimeEditorProfileAndActionAccessAreRoleAware() throws Exception {
        metadataCatalogService.saveEditor(new EditorDefinition(
            "editor:customer",
            "Customer Maintenance",
            "erp.dbo",
            "customer",
            ObjectType.TABLE,
            List.of("customer_id"),
            List.of("customer_id"),
            Map.of(),
            true,
            true,
            false,
            true,
            new AuditPolicy(true, false, true, true, true),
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
                    List.of("approver"),
                    List.of("approver")
                )
            ),
            List.of(),
            List.of(
                new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of(), Map.of()),
                new ActionDefinition("approve", "Approve", ActionType.APPROVE, true, true, List.of("approver"), Map.of())
            ),
            List.of("editor-user")
        ));

        metadataCatalogService.saveProfile(new EditorProfile(
            "profile:customer:default",
            "editor:customer",
            "default",
            "Customer Default",
            "Default customer maintenance profile",
            Map.of("layoutType", "two-column"),
            Map.of(),
            Map.of(),
            List.of(),
            List.of("details"),
            List.of("change-history")
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-300",
            "editor-operator",
            "Editor Operator",
            "editor@example.com",
            List.of(),
            List.of("editor-user"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-301",
            "editor-approver",
            "Editor Approver",
            "approver@example.com",
            List.of(),
            List.of("editor-user", "approver"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-302",
            "viewer-only",
            "Viewer Only",
            "viewer-only@example.com",
            List.of(),
            List.of("viewer"),
            true
        ));

        mockMvc.perform(get("/api/runtime/editors/editor:customer")
                .with(user("editor-operator").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor:customer"))
            .andExpect(jsonPath("$.fields.length()").value(1))
            .andExpect(jsonPath("$.fields[0].name").value("customer_id"));

        mockMvc.perform(get("/api/runtime/editors/editor:customer")
                .with(user("editor-approver").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fields.length()").value(2));

        mockMvc.perform(get("/api/runtime/profiles/profile:customer:default")
                .with(user("editor-operator").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("profile:customer:default"));

        mockMvc.perform(get("/api/runtime/editors/editor:customer/actions")
                .with(user("editor-operator").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("save"))
            .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/runtime/editors/editor:customer/actions/approve")
                .with(user("editor-approver").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("approve"));

        mockMvc.perform(get("/api/runtime/editors/editor:customer/actions/approve")
                .with(user("editor-operator").roles("USER")))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/runtime/editors/editor:customer")
                .with(user("viewer-only").roles("USER")))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/runtime/profiles/profile:customer:default")
                .with(user("viewer-only").roles("USER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void runtimeGeneratorPlanAcceptsScopedOperatorWithoutAdminRole() throws Exception {
        String generatorPayload = """
            {
              \"id\": \"gen-runtime\",
              \"name\": \"customer-runtime-seed\",
              \"title\": \"Customer Runtime Seed Generator\",
              \"systemId\": \"erp.dbo\",
              \"objectName\": \"customer\",
              \"mode\": \"PARAMETERIZED_SQL\",
              \"inputs\": [
                {
                  \"name\": \"customerId\",
                  \"label\": \"Customer ID\",
                  \"dataType\": \"string\",
                  \"required\": true,
                  \"defaultValue\": \"C100\",
                  \"helpText\": \"Seed customer id\"
                }
              ],
              \"template\": \"insert into customer (customer_id) values ('{{customerId}}')\",
              \"previewEnabled\": true,
              \"approvalRequired\": true,
              \"allowedRoles\": [\"generator-admin\"],
              \"options\": {},
              \"description\": \"Creates a customer seed row\"
            }
            """;

        identityAdminService.saveUser(new DirectoryUser(
            "user-303",
            "runtime-generator",
            "Runtime Generator",
            "runtime-generator@example.com",
            List.of(),
            List.of("generator-admin"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-304",
            "runtime-viewer",
            "Runtime Viewer",
            "runtime-viewer@example.com",
            List.of(),
            List.of("viewer"),
            true
        ));

        mockMvc.perform(post("/api/admin/generators")
                .with(user("admin").roles("ADMIN"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(generatorPayload))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/runtime/generators/gen-runtime")
                .with(user("runtime-generator").roles("USER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("gen-runtime"));

        mockMvc.perform(post("/api/runtime/generators/gen-runtime/plan")
                .with(user("runtime-generator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":\"C901\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.previewText").value("insert into customer (customer_id) values ('C901')"));

        mockMvc.perform(post("/api/runtime/generators/gen-runtime/plan")
                .with(user("runtime-viewer").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":\"C999\"}"))
            .andExpect(status().isForbidden());
    }
}
