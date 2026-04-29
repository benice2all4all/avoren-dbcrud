package com.avoren.metadata.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.avoren.ddl.service.SchemaInventoryService;
import com.avoren.editor.service.EditorGenerationService;
import com.avoren.editor.service.EditorRegistryService;
import com.avoren.metadata.BatchJobDefinition;
import com.avoren.metadata.ConnectionReference;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorProfile;
import com.avoren.metadata.MetadataCatalog;
import com.avoren.metadata.RegistryBrowserCounts;
import com.avoren.metadata.RegistryBrowserSnapshot;
import com.avoren.metadata.RoleDefinition;
import com.avoren.metadata.SystemDefinition;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.profile.service.ProfileGenerationService;
import com.avoren.profile.service.ProfileRegistryService;
import com.avoren.relationship.service.RelationshipService;

@RestController
@RequestMapping("/api/admin/metadata")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class MetadataAdminController {

    private final MetadataCatalogService catalogService;
    private final EditorGenerationService editorGenerationService;
    private final ProfileGenerationService profileGenerationService;
    private final SchemaInventoryService schemaInventoryService;
    private final RelationshipService relationshipService;
    private final EditorRegistryService editorRegistryService;
    private final ProfileRegistryService profileRegistryService;

    public MetadataAdminController(
        MetadataCatalogService catalogService,
        EditorGenerationService editorGenerationService,
        ProfileGenerationService profileGenerationService,
        SchemaInventoryService schemaInventoryService,
        RelationshipService relationshipService,
        EditorRegistryService editorRegistryService,
        ProfileRegistryService profileRegistryService
    ) {
        this.catalogService = catalogService;
        this.editorGenerationService = editorGenerationService;
        this.profileGenerationService = profileGenerationService;
        this.schemaInventoryService = schemaInventoryService;
        this.relationshipService = relationshipService;
        this.editorRegistryService = editorRegistryService;
        this.profileRegistryService = profileRegistryService;
    }

    @GetMapping("/catalog")
    public MetadataCatalog catalog() {
        return catalogService.catalog();
    }

    @GetMapping("/registry-browser")
    public RegistryBrowserSnapshot registryBrowser() {
        List<SystemDefinition> systems = catalogService.systems();
        List<ConnectionReference> connections = catalogService.connections();
        List<EditorDefinition> editors = catalogService.editors();
        List<EditorProfile> profiles = catalogService.profiles();
        List<RoleDefinition> roles = catalogService.roles();
        List<BatchJobDefinition> batchJobs = catalogService.batchJobs();
        List<com.avoren.metadata.ServerDefinition> servers = schemaInventoryService.servers();
        List<com.avoren.metadata.DatabaseDefinition> databases = schemaInventoryService.databases();
        List<com.avoren.metadata.SchemaDefinition> schemas = schemaInventoryService.schemas();
        List<com.avoren.metadata.DataObjectDefinition> dataObjects = schemaInventoryService.dataObjects();
        List<com.avoren.metadata.ObjectRelationshipDefinition> inferredRelationships = relationshipService.inferredRelationships();
        List<com.avoren.metadata.ObjectRelationshipDefinition> storedRelationships = relationshipService.storedRelationships();
        List<com.avoren.metadata.EditorRegistryEntry> editorRegistryEntries = editorRegistryService.entries();
        List<com.avoren.metadata.ProfileRegistryEntry> profileRegistryEntries = profileRegistryService.entries();

        RegistryBrowserCounts counts = new RegistryBrowserCounts(
            systems.size(),
            connections.size(),
            servers.size(),
            databases.size(),
            schemas.size(),
            dataObjects.size(),
            inferredRelationships.size(),
            storedRelationships.size(),
            editors.size(),
            editorRegistryEntries.size(),
            profiles.size(),
            profileRegistryEntries.size(),
            roles.size(),
            batchJobs.size()
        );

        return new RegistryBrowserSnapshot(
            counts,
            systems,
            connections,
            servers,
            databases,
            schemas,
            dataObjects,
            inferredRelationships,
            storedRelationships,
            editors,
            editorRegistryEntries,
            profiles,
            profileRegistryEntries,
            roles,
            batchJobs
        );
    }

    @GetMapping("/systems")
    public List<SystemDefinition> systems() {
        return catalogService.systems();
    }

    @PostMapping("/systems")
    @ResponseStatus(HttpStatus.CREATED)
    public SystemDefinition createSystem(@RequestBody SystemDefinition definition) {
        return catalogService.saveSystem(definition);
    }

    @PutMapping("/systems/{systemId}")
    public SystemDefinition updateSystem(@PathVariable String systemId, @RequestBody SystemDefinition definition) {
        return catalogService.saveSystem(new SystemDefinition(
            systemId,
            definition.name(),
            definition.type(),
            definition.description(),
            definition.connectionRefId(),
            definition.enabled()
        ));
    }

    @GetMapping("/connections")
    public List<ConnectionReference> connections() {
        return catalogService.connections();
    }

    @PostMapping("/connections")
    @ResponseStatus(HttpStatus.CREATED)
    public ConnectionReference createConnection(@RequestBody ConnectionReference definition) {
        return catalogService.saveConnection(definition);
    }

    @PutMapping("/connections/{connectionId}")
    public ConnectionReference updateConnection(@PathVariable String connectionId, @RequestBody ConnectionReference definition) {
        return catalogService.saveConnection(new ConnectionReference(
            connectionId,
            definition.name(),
            definition.secretKey(),
            definition.environment(),
            definition.driverType(),
            definition.driverClassName(),
            definition.jdbcUrl(),
            definition.options(),
            definition.parameters(),
            definition.host(),
            definition.port(),
            definition.databaseName(),
            definition.allowedRoles(),
            definition.notes(),
            definition.validationQuery(),
            definition.enabled()
        ));
    }

    @GetMapping("/editors")
    public List<EditorDefinition> editors() {
        return catalogService.editors();
    }

    @GetMapping("/editors/{editorId}")
    public EditorDefinition editor(@PathVariable String editorId) {
        return catalogService.findEditor(editorId);
    }

    @GetMapping("/editor-recommendations/{dataObjectId}")
    public EditorDefinition recommendEditor(@PathVariable String dataObjectId) {
        return editorGenerationService.recommendEditor(dataObjectId);
    }

    @PostMapping("/editor-recommendations/{dataObjectId}/accept")
    public EditorDefinition acceptRecommendedEditor(@PathVariable String dataObjectId) {
        return editorGenerationService.acceptRecommendedEditor(dataObjectId);
    }

    @PostMapping("/editors")
    @ResponseStatus(HttpStatus.CREATED)
    public EditorDefinition createEditor(@RequestBody EditorDefinition definition) {
        return catalogService.saveEditor(definition);
    }

    @PutMapping("/editors/{editorId}")
    public EditorDefinition updateEditor(@PathVariable String editorId, @RequestBody EditorDefinition definition) {
        return catalogService.saveEditor(new EditorDefinition(
            editorId,
            definition.name(),
            definition.systemId(),
            definition.baseObject(),
            definition.objectType(),
            definition.primaryKeyFields(),
            definition.defaultSortFields(),
            definition.defaultFilters(),
            definition.allowCreate(),
            definition.allowUpdate(),
            definition.allowDelete(),
            definition.allowBulkUpdate(),
            definition.auditPolicy(),
            definition.transactionPolicy(),
            definition.fields(),
            definition.relationships(),
            definition.actions(),
            definition.allowedRoles()
        ));
    }

    @GetMapping("/profiles")
    public List<EditorProfile> profiles() {
        return catalogService.profiles();
    }

    @GetMapping("/profiles/{profileId}")
    public EditorProfile profile(@PathVariable String profileId) {
        return catalogService.findProfile(profileId);
    }

    @GetMapping("/profile-recommendations/{editorId}")
    public EditorProfile recommendProfile(@PathVariable String editorId) {
        return profileGenerationService.recommendProfile(editorId);
    }

    @PostMapping("/profile-recommendations/{editorId}/accept")
    public EditorProfile acceptRecommendedProfile(@PathVariable String editorId) {
        return profileGenerationService.acceptRecommendedProfile(editorId);
    }

    @PostMapping("/profiles")
    @ResponseStatus(HttpStatus.CREATED)
    public EditorProfile createProfile(@RequestBody EditorProfile definition) {
        return catalogService.saveProfile(definition);
    }

    @PutMapping("/profiles/{profileId}")
    public EditorProfile updateProfile(@PathVariable String profileId, @RequestBody EditorProfile definition) {
        return catalogService.saveProfile(new EditorProfile(
            profileId,
            definition.editorId(),
            definition.profileName(),
            definition.title(),
            definition.description(),
            definition.layout(),
            definition.fieldOverrides(),
            definition.actionOverrides(),
            definition.warnings(),
            definition.tabs(),
            definition.relatedPanels()
        ));
    }

    @GetMapping("/roles")
    public List<RoleDefinition> roles() {
        return catalogService.roles();
    }

    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public RoleDefinition createRole(@RequestBody RoleDefinition definition) {
        return catalogService.saveRole(definition);
    }

    @PutMapping("/roles/{roleId}")
    public RoleDefinition updateRole(@PathVariable String roleId, @RequestBody RoleDefinition definition) {
        return catalogService.saveRole(new RoleDefinition(
            roleId,
            definition.name(),
            definition.description(),
            definition.sourceType(),
            definition.externalGroupNames(),
            definition.permissionRules()
        ));
    }

    @GetMapping("/batch-jobs")
    public List<BatchJobDefinition> batchJobs() {
        return catalogService.batchJobs();
    }

    @PostMapping("/batch-jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public BatchJobDefinition createBatchJob(@RequestBody BatchJobDefinition definition) {
        return catalogService.saveBatchJob(definition);
    }
}
