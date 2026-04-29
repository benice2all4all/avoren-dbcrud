package com.avoren.bootstrap;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.avoren.ddl.service.SchemaInventoryService;
import com.avoren.editor.service.EditorRegistryService;
import com.avoren.identity.service.IdentityAdminService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.AdGroupRoleMapping;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.BatchJobDefinition;
import com.avoren.metadata.ColumnDefinition;
import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.DataObjectDefinition;
import com.avoren.metadata.DatabaseDefinition;
import com.avoren.metadata.DirectoryUser;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.EditorRegistryEntry;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.PermissionRule;
import com.avoren.metadata.ProfileRegistryEntry;
import com.avoren.metadata.RelationshipDefinition;
import com.avoren.metadata.RoleDefinition;
import com.avoren.metadata.SchemaDefinition;
import com.avoren.metadata.ServerDefinition;
import com.avoren.metadata.SystemDefinition;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.DataObjectType;
import com.avoren.metadata.enums.EditorStatus;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.PermissionTargetType;
import com.avoren.metadata.enums.PermissionType;
import com.avoren.metadata.enums.ProfileStatus;
import com.avoren.metadata.enums.SystemType;
import com.avoren.metadata.enums.WidgetType;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.profile.service.ProfileRegistryService;
import com.avoren.relationship.service.RelationshipService;

@Component
@Order(0)
public class DemoBootstrapData implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoBootstrapData.class);

    private final DemoBootstrapProperties properties;
    private final MetadataCatalogService metadataCatalogService;
    private final SchemaInventoryService schemaInventoryService;
    private final IdentityAdminService identityAdminService;
    private final RelationshipService relationshipService;
    private final EditorRegistryService editorRegistryService;
    private final ProfileRegistryService profileRegistryService;

    public DemoBootstrapData(
        DemoBootstrapProperties properties,
        MetadataCatalogService metadataCatalogService,
        SchemaInventoryService schemaInventoryService,
        IdentityAdminService identityAdminService,
        RelationshipService relationshipService,
        EditorRegistryService editorRegistryService,
        ProfileRegistryService profileRegistryService
    ) {
        this.properties = properties;
        this.metadataCatalogService = metadataCatalogService;
        this.schemaInventoryService = schemaInventoryService;
        this.identityAdminService = identityAdminService;
        this.relationshipService = relationshipService;
        this.editorRegistryService = editorRegistryService;
        this.profileRegistryService = profileRegistryService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.bootstrap()) {
            log.info("Demo bootstrap disabled (platform.demo.bootstrap=false)");
            return;
        }

        seedMetadata();
        seedSchemaInventory();
        seedRelationships();
        seedEditorsAndProfiles();
        seedIdentity();
        seedOperations();

        log.info("Demo bootstrap ready: admin shell at /admin/index.html");
        log.info("Demo local admin username: {}", properties.adminUsername());
        log.info("Demo local admin directory roles: platform-admin, connection_manager, customer-admin");
        log.info("Demo runtime editor: editor:customer | Demo profile: profile:customer:operations");
    }

    private void seedMetadata() {
        metadataCatalogService.saveConnection(new ConnectionReference(
            "demo-sqlserver-erp",
            "Demo ERP SQL Server",
            "secret/demo/sqlserver/erp",
            "demo",
            "sqlserver",
            "com.microsoft.sqlserver.jdbc.SQLServerDriver",
            "jdbc:sqlserver://demo-sql.internal:1433;databaseName=ERPDEMO;encrypt=true;trustServerCertificate=true",
            Map.of("ssl", true, "connectTimeoutSeconds", 5),
            Map.of("applicationName", "rolecrud-demo")
        ));

        metadataCatalogService.saveSystem(new SystemDefinition(
            "erp-demo",
            "ERP Demo",
            SystemType.SQL_SERVER,
            "Demo ERP landscape used to populate the admin shell out of the box.",
            "demo-sqlserver-erp",
            true
        ));

        metadataCatalogService.saveRole(platformAdminRole());
        metadataCatalogService.saveRole(connectionManagerRole());
        metadataCatalogService.saveRole(customerAdminRole());
        metadataCatalogService.saveRole(customerApproverRole());
        metadataCatalogService.saveRole(customerViewerRole());
    }

    private void seedSchemaInventory() {
        schemaInventoryService.saveServer(new ServerDefinition(
            "demo-sql-01",
            "Demo SQL 01",
            "demo-sql.internal",
            1433,
            "Seeded SQL Server host for local demos.",
            "demo-sqlserver-erp",
            true
        ));

        schemaInventoryService.saveDatabase(new DatabaseDefinition(
            "erpdemo",
            "demo-sql-01",
            "ERPDEMO",
            "Seeded ERP demo database",
            true
        ));

        schemaInventoryService.saveSchema(new SchemaDefinition(
            "erpdemo:dbo",
            "erpdemo",
            "dbo",
            "dbo",
            "Primary application schema",
            true
        ));

        schemaInventoryService.saveDataObject(customerObject());
        schemaInventoryService.saveDataObject(customerStatusObject());
        schemaInventoryService.saveDataObject(orderObject());
    }

    private void seedRelationships() {
        relationshipService.saveRelationship(new com.avoren.metadata.ObjectRelationshipDefinition(
            "erpdemo:dbo:customer->erpdemo:dbo:customer_status:status_id",
            "erpdemo:dbo:customer",
            "status_id",
            "erpdemo:dbo:customer_status",
            "id",
            com.avoren.metadata.enums.RelationshipType.MANY_TO_ONE,
            false,
            "customer.status_id = customer_status.id",
            "Seeded relationship for the customer lifecycle lookup",
            true
        ));
    }

    private void seedEditorsAndProfiles() {
        metadataCatalogService.saveEditor(customerEditor());
        metadataCatalogService.saveProfile(customerProfile());

        editorRegistryService.save(new EditorRegistryEntry(
            "registry:editor:customer",
            "erp-demo.customer.operations",
            "Customer Operations Console",
            "erp-demo",
            "erpdemo:dbo",
            "customer",
            "Daily customer support and operations",
            "platform-demo",
            EditorStatus.ACTIVE,
            List.of("demo", "customer", "operations", "seeded"),
            "Seeded editor registry entry so the admin shell has a meaningful landing state."
        ));

        profileRegistryService.save(new ProfileRegistryEntry(
            "registry:profile:customer:operations",
            "erp-demo.customer.operations.default",
            "editor:customer",
            "operations",
            "Customer Operations Workspace",
            "platform-demo",
            ProfileStatus.ACTIVE,
            List.of("demo", "operations", "customer"),
            "Seeded profile registry entry for the customer operations workspace."
        ));
    }

    private void seedIdentity() {
        identityAdminService.saveUser(new DirectoryUser(
            "user:local:" + properties.adminUsername(),
            properties.adminUsername(),
            properties.adminDisplayName(),
            properties.adminEmail(),
            List.of("PLATFORM_DEMO_ADMINS", "ERP_CUSTOMER_SUPPORT"),
            List.of("platform-admin", "connection_manager", "customer-admin"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user:demo:casey-approver",
            "casey.approver",
            "Casey Approver",
            "casey.approver@example.com",
            List.of("ERP_CUSTOMER_APPROVERS"),
            List.of("customer-approver"),
            true
        ));

        identityAdminService.saveUser(new DirectoryUser(
            "user:demo:vivian-viewer",
            "vivian.viewer",
            "Vivian Viewer",
            "vivian.viewer@example.com",
            List.of("ERP_CUSTOMER_VIEWERS"),
            List.of("customer-viewer"),
            true
        ));

        identityAdminService.saveMapping(new AdGroupRoleMapping(
            "mapping:platform-demo-admins",
            "PLATFORM_DEMO_ADMINS",
            "platform-admin",
            true,
            "Lets the local bootstrap admin reach the admin APIs immediately after first startup."
        ));

        identityAdminService.saveMapping(new AdGroupRoleMapping(
            "mapping:customer-approvers",
            "ERP_CUSTOMER_APPROVERS",
            "customer-approver",
            true,
            "Seeded approver mapping for demo identity browsing."
        ));

        identityAdminService.saveMapping(new AdGroupRoleMapping(
            "mapping:customer-viewers",
            "ERP_CUSTOMER_VIEWERS",
            "customer-viewer",
            true,
            "Seeded viewer mapping for demo identity browsing."
        ));
    }

    private void seedOperations() {
        metadataCatalogService.saveBatchJob(new BatchJobDefinition(
            "batch:customer:status-sync",
            "editor:customer",
            "Customer status sync",
            "BULK_UPDATE",
            "status_id in (2,3) and credit_hold = false",
            Map.of("status_id", 4, "status_label", "Ready for renewal outreach"),
            true,
            250,
            500,
            5000
        ));
    }

    private RoleDefinition platformAdminRole() {
        return new RoleDefinition(
            "platform-admin",
            "Platform Admin",
            "Full administrative access to platform metadata, identity, and runtime surfaces.",
            "LOCAL",
            List.of("PLATFORM_DEMO_ADMINS"),
            List.of(
                new PermissionRule(
                    "perm:platform-admin:metadata",
                    "platform-admin",
                    PermissionTargetType.SYSTEM,
                    "erp-demo",
                    PermissionType.ADMINISTER,
                    true,
                    null
                )
            )
        );
    }

    private RoleDefinition connectionManagerRole() {
        return new RoleDefinition(
            "connection_manager",
            "Connection Manager",
            "Can register and maintain reusable database connections for the platform.",
            "LOCAL",
            List.of(),
            List.of()
        );
    }

    private RoleDefinition customerAdminRole() {
        return new RoleDefinition(
            "customer-admin",
            "Customer Admin",
            "Operational admin role for the seeded customer workspace.",
            "LOCAL",
            List.of("ERP_CUSTOMER_SUPPORT"),
            List.of(
                new PermissionRule(
                    "perm:customer-admin:editor",
                    "customer-admin",
                    PermissionTargetType.EDITOR,
                    "editor:customer",
                    PermissionType.UPDATE,
                    true,
                    null
                )
            )
        );
    }

    private RoleDefinition customerApproverRole() {
        return new RoleDefinition(
            "customer-approver",
            "Customer Approver",
            "Can review and approve customer lifecycle changes.",
            "ACTIVE_DIRECTORY",
            List.of("ERP_CUSTOMER_APPROVERS"),
            List.of(
                new PermissionRule(
                    "perm:customer-approver:approve",
                    "customer-approver",
                    PermissionTargetType.ACTION,
                    "approve-status-change",
                    PermissionType.APPROVE_BULK,
                    true,
                    null
                )
            )
        );
    }

    private RoleDefinition customerViewerRole() {
        return new RoleDefinition(
            "customer-viewer",
            "Customer Viewer",
            "Read-only access to the seeded customer registry slice.",
            "ACTIVE_DIRECTORY",
            List.of("ERP_CUSTOMER_VIEWERS"),
            List.of(
                new PermissionRule(
                    "perm:customer-viewer:view",
                    "customer-viewer",
                    PermissionTargetType.EDITOR,
                    "editor:customer",
                    PermissionType.VIEW,
                    true,
                    null
                )
            )
        );
    }

    private DataObjectDefinition customerObject() {
        return new DataObjectDefinition(
            "erpdemo:dbo:customer",
            "erpdemo:dbo",
            "customer",
            DataObjectType.TABLE,
            "Seeded customer master used by the demo editor.",
            List.of(
                new ColumnDefinition("customer:id", "id", "INT", 10, 0, false, true, false, null),
                new ColumnDefinition("customer:customer_number", "customer_number", "VARCHAR", 24, 0, false, false, false, null),
                new ColumnDefinition("customer:display_name", "display_name", "VARCHAR", 160, 0, false, false, false, null),
                new ColumnDefinition("customer:email", "email", "VARCHAR", 180, 0, true, false, false, null),
                new ColumnDefinition("customer:status_id", "status_id", "INT", 10, 0, false, false, true, null),
                new ColumnDefinition("customer:credit_hold", "credit_hold", "BIT", 1, 0, false, false, false, "0"),
                new ColumnDefinition("customer:last_reviewed_at", "last_reviewed_at", "TIMESTAMP", null, null, true, false, false, null),
                new ColumnDefinition("customer:internal_note", "internal_note", "VARCHAR", 400, 0, true, false, false, null)
            ),
            true,
            true
        );
    }

    private DataObjectDefinition customerStatusObject() {
        return new DataObjectDefinition(
            "erpdemo:dbo:customer_status",
            "erpdemo:dbo",
            "customer_status",
            DataObjectType.TABLE,
            "Customer lifecycle lookup values.",
            List.of(
                new ColumnDefinition("customer_status:id", "id", "INT", 10, 0, false, true, false, null),
                new ColumnDefinition("customer_status:code", "code", "VARCHAR", 32, 0, false, false, false, null),
                new ColumnDefinition("customer_status:label", "label", "VARCHAR", 80, 0, false, false, false, null),
                new ColumnDefinition("customer_status:sort_order", "sort_order", "INT", 10, 0, false, false, false, "0")
            ),
            false,
            true
        );
    }

    private DataObjectDefinition orderObject() {
        return new DataObjectDefinition(
            "erpdemo:dbo:orders",
            "erpdemo:dbo",
            "orders",
            DataObjectType.TABLE,
            "Related sales order object so inferred relationships have something to connect to.",
            List.of(
                new ColumnDefinition("orders:id", "id", "INT", 10, 0, false, true, false, null),
                new ColumnDefinition("orders:customer_id", "customer_id", "INT", 10, 0, false, false, true, null),
                new ColumnDefinition("orders:order_number", "order_number", "VARCHAR", 32, 0, false, false, false, null),
                new ColumnDefinition("orders:order_total", "order_total", "DECIMAL", 18, 2, false, false, false, null),
                new ColumnDefinition("orders:status", "status", "VARCHAR", 32, 0, false, false, false, null)
            ),
            false,
            true
        );
    }

    private EditorDefinition customerEditor() {
        return new EditorDefinition(
            "editor:customer",
            "Customer Operations Console",
            "erp-demo",
            "customer",
            ObjectType.TABLE,
            List.of("id"),
            List.of("display_name"),
            Map.of("status_id", 1),
            true,
            true,
            false,
            true,
            new AuditPolicy(true, false, true, true, true),
            "PER_OBJECT",
            List.of(
                new FieldDefinition("field:id", "id", "Customer ID", "id", "integer", false, false, true, true, true, WidgetType.READ_ONLY, List.of(), List.of(), List.of()),
                new FieldDefinition("field:customer_number", "customer_number", "Customer Number", "customer_number", "string", false, false, true, true, true, WidgetType.TEXT, List.of("max:24"), List.of(), List.of()),
                new FieldDefinition("field:display_name", "display_name", "Display Name", "display_name", "string", false, true, true, true, true, WidgetType.TEXT, List.of("max:160"), List.of(), List.of("customer-admin", "customer-approver")),
                new FieldDefinition("field:email", "email", "Email", "email", "string", true, true, false, true, true, WidgetType.TEXT, List.of("email"), List.of(), List.of("customer-admin")),
                new FieldDefinition("field:status_id", "status_id", "Lifecycle Status", "status_id", "integer", false, true, true, true, true, WidgetType.SELECT, List.of(), List.of(), List.of("customer-admin", "customer-approver")),
                new FieldDefinition("field:credit_hold", "credit_hold", "Credit Hold", "credit_hold", "boolean", false, true, false, true, true, WidgetType.CHECKBOX, List.of(), List.of(), List.of("customer-admin")),
                new FieldDefinition("field:last_reviewed_at", "last_reviewed_at", "Last Reviewed", "last_reviewed_at", "datetime", true, false, false, false, true, WidgetType.READ_ONLY, List.of(), List.of(), List.of()),
                new FieldDefinition("field:internal_note", "internal_note", "Internal Note", "internal_note", "string", true, true, false, false, false, WidgetType.TEXTAREA, List.of("max:400"), List.of("customer-admin", "customer-approver"), List.of("customer-admin"))
            ),
            List.<RelationshipDefinition>of(),
            List.of(
                new ActionDefinition("save-customer", "Save customer", ActionType.UPDATE, false, false, List.of("customer-admin", "customer-approver"), Map.of("mutationType", "update")),
                new ActionDefinition("approve-status-change", "Approve status change", ActionType.APPROVE, true, true, List.of("customer-approver"), Map.of("reasonRequired", true)),
                new ActionDefinition("bulk-renewal-preview", "Preview renewal batch", ActionType.BULK_UPDATE, true, true, List.of("customer-admin"), Map.of("batchJobId", "batch:customer:status-sync"))
            ),
            List.of("customer-admin", "customer-approver", "platform-admin")
        );
    }

    private EditorProfile customerProfile() {
        return new EditorProfile(
            "profile:customer:operations",
            "editor:customer",
            "operations",
            "Customer Operations Workspace",
            "Seeded default profile for the customer operations console.",
            Map.of(
                "layoutType", "two-column",
                "primaryPanel", "record-detail",
                "secondaryPanel", "audit-history"
            ),
            Map.of(
                "internal_note", Map.of("expanded", true),
                "status_id", Map.of("highlight", "warning")
            ),
            Map.of(
                "save-customer", Map.of("placement", "header-primary"),
                "approve-status-change", Map.of("placement", "header-secondary")
            ),
            List.of(
                "Status changes require an approval reason.",
                "Bulk renewal updates run in preview-first mode."
            ),
            List.of("details", "orders", "audit"),
            List.of("identity-context", "relationship-map", "recent-mutations")
        );
    }
}
