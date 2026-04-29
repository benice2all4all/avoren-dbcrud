package com.avoren.metadata;

import java.util.List;

public record RegistryBrowserSnapshot(
    RegistryBrowserCounts counts,
    List<SystemDefinition> systems,
    List<ConnectionReference> connections,
    List<ServerDefinition> servers,
    List<DatabaseDefinition> databases,
    List<SchemaDefinition> schemas,
    List<DataObjectDefinition> dataObjects,
    List<ObjectRelationshipDefinition> inferredRelationships,
    List<ObjectRelationshipDefinition> storedRelationships,
    List<EditorDefinition> editors,
    List<EditorRegistryEntry> editorRegistryEntries,
    List<EditorProfile> profiles,
    List<ProfileRegistryEntry> profileRegistryEntries,
    List<RoleDefinition> roles,
    List<BatchJobDefinition> batchJobs
) {
}
