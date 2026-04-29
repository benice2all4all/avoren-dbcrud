package com.avoren.ddl.api;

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
import com.avoren.metadata.DataObjectDefinition;
import com.avoren.metadata.DatabaseDefinition;
import com.avoren.metadata.SchemaDefinition;
import com.avoren.metadata.SchemaInventory;
import com.avoren.metadata.ServerDefinition;

@RestController
@RequestMapping("/api/admin/schema")
@PreAuthorize("@authorizationService.canAccessAdminApi(authentication)")
public class SchemaInventoryController {

    private final SchemaInventoryService schemaInventoryService;

    public SchemaInventoryController(SchemaInventoryService schemaInventoryService) {
        this.schemaInventoryService = schemaInventoryService;
    }

    @GetMapping("/inventory")
    public SchemaInventory inventory() {
        return schemaInventoryService.inventory();
    }

    @GetMapping("/servers")
    public List<ServerDefinition> servers() {
        return schemaInventoryService.servers();
    }

    @GetMapping("/servers/{serverId}")
    public ServerDefinition server(@PathVariable String serverId) {
        return schemaInventoryService.findServer(serverId);
    }

    @PostMapping("/servers")
    @ResponseStatus(HttpStatus.CREATED)
    public ServerDefinition createServer(@RequestBody ServerDefinition definition) {
        return schemaInventoryService.saveServer(definition);
    }

    @PutMapping("/servers/{serverId}")
    public ServerDefinition updateServer(@PathVariable String serverId, @RequestBody ServerDefinition definition) {
        return schemaInventoryService.saveServer(new ServerDefinition(
            serverId,
            definition.name(),
            definition.host(),
            definition.port(),
            definition.description(),
            definition.connectionRefId(),
            definition.enabled()
        ));
    }

    @GetMapping("/databases")
    public List<DatabaseDefinition> databases() {
        return schemaInventoryService.databases();
    }

    @GetMapping("/databases/{databaseId}")
    public DatabaseDefinition database(@PathVariable String databaseId) {
        return schemaInventoryService.findDatabase(databaseId);
    }

    @PostMapping("/databases")
    @ResponseStatus(HttpStatus.CREATED)
    public DatabaseDefinition createDatabase(@RequestBody DatabaseDefinition definition) {
        return schemaInventoryService.saveDatabase(definition);
    }

    @PutMapping("/databases/{databaseId}")
    public DatabaseDefinition updateDatabase(@PathVariable String databaseId, @RequestBody DatabaseDefinition definition) {
        return schemaInventoryService.saveDatabase(new DatabaseDefinition(
            databaseId,
            definition.serverId(),
            definition.name(),
            definition.description(),
            definition.enabled()
        ));
    }

    @GetMapping("/schemas")
    public List<SchemaDefinition> schemas() {
        return schemaInventoryService.schemas();
    }

    @GetMapping("/schemas/{schemaId}")
    public SchemaDefinition schema(@PathVariable String schemaId) {
        return schemaInventoryService.findSchema(schemaId);
    }

    @PostMapping("/schemas")
    @ResponseStatus(HttpStatus.CREATED)
    public SchemaDefinition createSchema(@RequestBody SchemaDefinition definition) {
        return schemaInventoryService.saveSchema(definition);
    }

    @PutMapping("/schemas/{schemaId}")
    public SchemaDefinition updateSchema(@PathVariable String schemaId, @RequestBody SchemaDefinition definition) {
        return schemaInventoryService.saveSchema(new SchemaDefinition(
            schemaId,
            definition.databaseId(),
            definition.name(),
            definition.nativeName(),
            definition.description(),
            definition.enabled()
        ));
    }

    @GetMapping("/objects")
    public List<DataObjectDefinition> dataObjects() {
        return schemaInventoryService.dataObjects();
    }

    @GetMapping("/objects/{objectId}")
    public DataObjectDefinition dataObject(@PathVariable String objectId) {
        return schemaInventoryService.findDataObject(objectId);
    }

    @PostMapping("/objects")
    @ResponseStatus(HttpStatus.CREATED)
    public DataObjectDefinition createDataObject(@RequestBody DataObjectDefinition definition) {
        return schemaInventoryService.saveDataObject(definition);
    }

    @PutMapping("/objects/{objectId}")
    public DataObjectDefinition updateDataObject(@PathVariable String objectId, @RequestBody DataObjectDefinition definition) {
        return schemaInventoryService.saveDataObject(new DataObjectDefinition(
            objectId,
            definition.schemaId(),
            definition.name(),
            definition.type(),
            definition.description(),
            definition.columns(),
            definition.generateDefaultEditor(),
            definition.enabled()
        ));
    }
}
