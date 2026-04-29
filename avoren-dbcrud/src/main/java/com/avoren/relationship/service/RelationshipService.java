package com.avoren.relationship.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.avoren.ddl.service.SchemaInventoryService;
import com.avoren.metadata.DataObjectDefinition;
import com.avoren.metadata.ObjectRelationshipDefinition;
import com.avoren.metadata.enums.RelationshipType;

@Service
public class RelationshipService {

    private final SchemaInventoryService schemaInventoryService;
    private final Map<String, ObjectRelationshipDefinition> storedRelationships = new ConcurrentHashMap<>();

    public RelationshipService(SchemaInventoryService schemaInventoryService) {
        this.schemaInventoryService = schemaInventoryService;
    }

    public List<ObjectRelationshipDefinition> storedRelationships() {
        return List.copyOf(storedRelationships.values());
    }

    public ObjectRelationshipDefinition findStoredRelationship(String relationshipId) {
        ObjectRelationshipDefinition relationship = storedRelationships.get(relationshipId);
        if (relationship == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Relationship not found: " + relationshipId);
        }
        return relationship;
    }

    public ObjectRelationshipDefinition saveRelationship(ObjectRelationshipDefinition definition) {
        storedRelationships.put(definition.id(), definition);
        return definition;
    }

    public List<ObjectRelationshipDefinition> inferredRelationships() {
        List<DataObjectDefinition> objects = schemaInventoryService.dataObjects();
        Map<String, ObjectRelationshipDefinition> inferred = new LinkedHashMap<>();

        for (DataObjectDefinition source : objects) {
            source.columns().forEach(column -> {
                String normalized = column.name().toLowerCase();
                if (!normalized.endsWith("_id") || normalized.equals("id")) {
                    return;
                }

                String baseName = normalized.substring(0, normalized.length() - 3);
                for (DataObjectDefinition target : objects) {
                    if (source.id().equals(target.id())) {
                        continue;
                    }

                    boolean looksLikeMatch = target.name().equalsIgnoreCase(baseName)
                        || target.name().equalsIgnoreCase(baseName + "s")
                        || target.name().equalsIgnoreCase(singularize(baseName));

                    boolean targetHasId = target.columns().stream().anyMatch(targetCol -> targetCol.name().equalsIgnoreCase("id"));
                    if (!looksLikeMatch || !targetHasId) {
                        continue;
                    }

                    ObjectRelationshipDefinition relationship = new ObjectRelationshipDefinition(
                        source.id() + "->" + target.id() + ":" + column.name(),
                        source.id(),
                        column.name(),
                        target.id(),
                        "id",
                        RelationshipType.MANY_TO_ONE,
                        true,
                        source.name() + "." + column.name() + " = " + target.name() + ".id",
                        "Inferred from *_id naming convention",
                        true
                    );
                    inferred.putIfAbsent(relationship.id(), relationship);
                }
            });
        }

        return new ArrayList<>(inferred.values());
    }

    private String singularize(String value) {
        if (value.endsWith("ies") && value.length() > 3) {
            return value.substring(0, value.length() - 3) + "y";
        }
        if (value.endsWith("s") && value.length() > 1) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
