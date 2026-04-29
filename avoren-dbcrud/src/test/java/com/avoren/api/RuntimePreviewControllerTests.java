package com.avoren.api;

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
class RuntimePreviewControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MetadataCatalogService metadataCatalogService;

    @Autowired
    private IdentityAdminService identityAdminService;

    @Test
    void previewEndpointsReturnDraftRuntimeContextWithoutSavingMetadata() throws Exception {
        seedUsers();
        metadataCatalogService.saveEditor(buildPersistedEditor());

        mockMvc.perform(post("/api/runtime/preview/editor")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "editor:customer-preview",
                      "name": "Draft Customer Workspace",
                      "systemId": "erp.dbo",
                      "baseObject": "customer",
                      "objectType": "TABLE",
                      "primaryKeyFields": ["customer_id"],
                      "defaultSortFields": ["customer_id"],
                      "defaultFilters": {},
                      "allowCreate": true,
                      "allowUpdate": true,
                      "allowDelete": true,
                      "allowBulkUpdate": true,
                      "auditPolicy": {
                        "enabled": true,
                        "captureBeforeValues": true,
                        "captureAfterValues": true,
                        "requireReasonForBulkUpdate": true,
                        "requireReasonForDelete": true
                      },
                      "transactionPolicy": "PER_OBJECT",
                      "fields": [
                        {
                          "id": "customer_id",
                          "name": "customer_id",
                          "label": "Customer ID",
                          "sourceExpression": "customer_id",
                          "dataType": "varchar",
                          "nullable": false,
                          "editable": false,
                          "required": true,
                          "searchable": true,
                          "sortable": true,
                          "widgetType": "TEXT",
                          "validationRules": [],
                          "visibleToRoles": [],
                          "editableByRoles": []
                        },
                        {
                          "id": "secret_note",
                          "name": "secret_note",
                          "label": "Secret Note",
                          "sourceExpression": "secret_note",
                          "dataType": "varchar",
                          "nullable": true,
                          "editable": false,
                          "required": false,
                          "searchable": false,
                          "sortable": false,
                          "widgetType": "TEXT",
                          "validationRules": [],
                          "visibleToRoles": ["approver"],
                          "editableByRoles": ["approver"]
                        }
                      ],
                      "relationships": [],
                      "actions": [
                        {
                          "id": "approve",
                          "label": "Approve",
                          "actionType": "APPROVE",
                          "requiresConfirmation": true,
                          "requiresReason": true,
                          "allowedRoles": ["approver"],
                          "options": {}
                        }
                      ],
                      "allowedRoles": ["editor-user"]
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("editor:customer-preview"))
            .andExpect(jsonPath("$.allowDelete").value(true))
            .andExpect(jsonPath("$.fields.length()").value(1))
            .andExpect(jsonPath("$.fields[0].name").value("customer_id"));

        mockMvc.perform(post("/api/runtime/preview/editor/actions")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "id": "editor:customer-preview",
                      "name": "Draft Customer Workspace",
                      "systemId": "erp.dbo",
                      "baseObject": "customer",
                      "objectType": "TABLE",
                      "primaryKeyFields": ["customer_id"],
                      "defaultSortFields": ["customer_id"],
                      "defaultFilters": {},
                      "allowCreate": true,
                      "allowUpdate": true,
                      "allowDelete": true,
                      "allowBulkUpdate": true,
                      "auditPolicy": {
                        "enabled": true,
                        "captureBeforeValues": true,
                        "captureAfterValues": true,
                        "requireReasonForBulkUpdate": true,
                        "requireReasonForDelete": true
                      },
                      "transactionPolicy": "PER_OBJECT",
                      "fields": [],
                      "relationships": [],
                      "actions": [
                        {
                          "id": "approve",
                          "label": "Approve",
                          "actionType": "APPROVE",
                          "requiresConfirmation": true,
                          "requiresReason": true,
                          "allowedRoles": ["approver"],
                          "options": {}
                        }
                      ],
                      "allowedRoles": ["editor-user"]
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/runtime/preview/mutations/delete/guard")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "editor": {
                        "id": "editor:customer-preview",
                        "name": "Draft Customer Workspace",
                        "systemId": "erp.dbo",
                        "baseObject": "customer",
                        "objectType": "TABLE",
                        "primaryKeyFields": ["customer_id"],
                        "defaultSortFields": ["customer_id"],
                        "defaultFilters": {},
                        "allowCreate": true,
                        "allowUpdate": true,
                        "allowDelete": true,
                        "allowBulkUpdate": true,
                        "auditPolicy": {
                          "enabled": true,
                          "captureBeforeValues": true,
                          "captureAfterValues": true,
                          "requireReasonForBulkUpdate": true,
                          "requireReasonForDelete": true
                        },
                        "transactionPolicy": "PER_OBJECT",
                        "fields": [],
                        "relationships": [],
                        "actions": [],
                        "allowedRoles": ["editor-user"]
                      },
                      "guardRequest": {
                        "targetCount": 1,
                        "approvalGranted": true,
                        "confirmationProvided": true,
                        "reason": "draft preview"
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.editorId").value("editor:customer-preview"))
            .andExpect(jsonPath("$.allowed").value(true))
            .andExpect(jsonPath("$.executable").value(true));

        mockMvc.perform(post("/api/runtime/preview/profile")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "editor": {
                        "id": "editor:customer-preview",
                        "name": "Draft Customer Workspace",
                        "systemId": "erp.dbo",
                        "baseObject": "customer",
                        "objectType": "TABLE",
                        "primaryKeyFields": ["customer_id"],
                        "defaultSortFields": ["customer_id"],
                        "defaultFilters": {},
                        "allowCreate": true,
                        "allowUpdate": true,
                        "allowDelete": true,
                        "allowBulkUpdate": true,
                        "auditPolicy": {
                          "enabled": true,
                          "captureBeforeValues": true,
                          "captureAfterValues": true,
                          "requireReasonForBulkUpdate": true,
                          "requireReasonForDelete": true
                        },
                        "transactionPolicy": "PER_OBJECT",
                        "fields": [],
                        "relationships": [],
                        "actions": [],
                        "allowedRoles": ["editor-user"]
                      },
                      "profile": {
                        "id": "profile:customer-preview:operations",
                        "editorId": "editor:customer-preview",
                        "profileName": "operations",
                        "title": "Draft Operations",
                        "description": "Unsaved runtime preview",
                        "layout": {"layoutType": "two-column"},
                        "fieldOverrides": {"customer_id": {"placement": "header"}},
                        "actionOverrides": {},
                        "warnings": ["Draft preview only"],
                        "tabs": ["details", "audit"],
                        "relatedPanels": ["history"]
                      }
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("profile:customer-preview:operations"))
            .andExpect(jsonPath("$.layout.layoutType").value("two-column"));

        mockMvc.perform(post("/api/runtime/editors/editor:customer-preview/mutations/delete/guard")
                .with(user("editor-operator").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "targetCount": 1,
                      "approvalGranted": true,
                      "confirmationProvided": true,
                      "reason": "persisted check"
                    }
                    """))
            .andExpect(status().isNotFound());
    }

    private void seedUsers() {
        identityAdminService.saveUser(new DirectoryUser(
            "user-700",
            "editor-operator",
            "Editor Operator",
            "editor@example.com",
            List.of(),
            List.of("editor-user"),
            true
        ));
    }

    private EditorDefinition buildPersistedEditor() {
        return new EditorDefinition(
            "editor:customer-live",
            "Persisted Customer Workspace",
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
                )
            ),
            List.of(),
            List.of(new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of(), Map.of())),
            List.of("editor-user")
        );
    }
}
