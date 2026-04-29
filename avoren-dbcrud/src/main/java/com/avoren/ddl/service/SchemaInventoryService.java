package com.avoren.ddl.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.avoren.metadata.DataObjectDefinition;
import com.avoren.metadata.DatabaseDefinition;
import com.avoren.metadata.SchemaDefinition;
import com.avoren.metadata.SchemaInventory;
import com.avoren.metadata.ServerDefinition;

@Service
public class SchemaInventoryService {

    private final Map<String, ServerDefinition> servers = new ConcurrentHashMap<>();
    private final Map<String, DatabaseDefinition> databases = new ConcurrentHashMap<>();
    private final Map<String, SchemaDefinition> schemas = new ConcurrentHashMap<>();
    private final Map<String, DataObjectDefinition> dataObjects = new ConcurrentHashMap<>();

    public SchemaInventory inventory() {
        return new SchemaInventory(sorted(servers), sorted(databases), sorted(schemas), sorted(dataObjects));
    }

    public List<ServerDefinition> servers() {
        return sorted(servers);
    }

    public ServerDefinition saveServer(ServerDefinition definition) {
        servers.put(definition.id(), definition);
        return definition;
    }

    public ServerDefinition findServer(String id) {
        return servers.get(id);
    }

    public List<DatabaseDefinition> databases() {
        return sorted(databases);
    }

    public DatabaseDefinition saveDatabase(DatabaseDefinition definition) {
        databases.put(definition.id(), definition);
        return definition;
    }

    public DatabaseDefinition findDatabase(String id) {
        return databases.get(id);
    }

    public List<SchemaDefinition> schemas() {
        return sorted(schemas);
    }

    public SchemaDefinition saveSchema(SchemaDefinition definition) {
        schemas.put(definition.id(), definition);
        return definition;
    }

    public SchemaDefinition findSchema(String id) {
        return schemas.get(id);
    }

    public List<DataObjectDefinition> dataObjects() {
        return sorted(dataObjects);
    }

    public DataObjectDefinition saveDataObject(DataObjectDefinition definition) {
        dataObjects.put(definition.id(), definition);
        return definition;
    }

    public DataObjectDefinition findDataObject(String id) {
        return dataObjects.get(id);
    }

    private <T> List<T> sorted(Map<String, T> values) {
        List<T> list = new ArrayList<>(values.values());
        list.sort(Comparator.comparing(Object::toString));
        return List.copyOf(list);
    }
}
