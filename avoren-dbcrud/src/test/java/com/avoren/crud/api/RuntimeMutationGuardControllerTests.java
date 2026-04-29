package com.avoren.crud.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.avoren.identity.service.IdentityAdminService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.WidgetType;

@SpringBootTest(properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.batch.BatchAutoConfiguration"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RuntimeMutationGuardControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MetadataCatalogService metadataCatalogService;

    @Autowired
    private IdentityAdminService identityAdminService;

    @Test
    void mutationGuardBlocksDangerousOperationUntilApprovalConfirmationAndReasonArePresent() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/delete/guard")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCount\":1}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(false))
            .andExpect(jsonPath("$.approvalRequired").value(true))
            .andExpect(jsonPath("$.confirmationRequired").value(true))
            .andExpect(jsonPath("$.reasonRequired").value(true))
            .andExpect(jsonPath("$.executable").value(false))
            .andExpect(jsonPath("$.blockingReasons.length()").value(4));

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/delete/guard")
                .with(user("editor-approver").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCount\":1,\"approvalGranted\":true,\"confirmationProvided\":true,\"reason\":\"duplicate customer\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(false))
            .andExpect(jsonPath("$.executable").value(false))
            .andExpect(jsonPath("$.blockingReasons[0]").value("Editor editor:customer does not allow delete operations."));
    }

    @Test
    void mutationGuardAllowsSingleRecordUpdateButEscalatesBulkStyleUpdate() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/update/guard")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCount\":1}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(true))
            .andExpect(jsonPath("$.approvalRequired").value(false))
            .andExpect(jsonPath("$.executable").value(true));

        mockMvc.perform(post("/api/runtime/editors/editor:customer/mutations/update/guard")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCount\":25}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(true))
            .andExpect(jsonPath("$.approvalRequired").value(true))
            .andExpect(jsonPath("$.confirmationRequired").value(true))
            .andExpect(jsonPath("$.reasonRequired").value(true))
            .andExpect(jsonPath("$.executable").value(false));
    }

    @Test
    void actionGuardUsesActionMetadataAndApprovalPatternForDangerousActions() throws Exception {
        seedEditor();
        seedUsers();

        mockMvc.perform(post("/api/runtime/editors/editor:customer/actions/approve/guard")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCount\":1}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/runtime/editors/editor:customer/actions/approve/guard")
                .with(user("editor-approver").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetCount\":1,\"approvalGranted\":true,\"confirmationProvided\":true,\"reason\":\"manager sign-off\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(true))
            .andExpect(jsonPath("$.approvalRequired").value(true))
            .andExpect(jsonPath("$.confirmationRequired").value(true))
            .andExpect(jsonPath("$.reasonRequired").value(true))
            .andExpect(jsonPath("$.executable").value(true));
    }

    private void seedEditor() {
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
            List.of(new FieldDefinition(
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
            )),
            List.of(),
            List.of(
                new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of(), Map.of()),
                new ActionDefinition("approve", "Approve", ActionType.APPROVE, true, true, List.of("approver"), Map.of())
            ),
            List.of("editor-user")
        ));
    }

    private void seedUsers() {
        identityAdminService.saveUser(new DirectoryUser(
            "user-400",
            "editor-operator",
            "Editor Operator",
            "editor@example.com",
            List.of(),
            List.of("editor-user"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user-401",
            "editor-approver",
            "Editor Approver",
            "approver@example.com",
            List.of(),
            List.of("editor-user", "approver"),
            true
        ));
    }
}
