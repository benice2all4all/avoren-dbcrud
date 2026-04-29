package com.avoren.metadata;

public record RegistryBrowserCounts(
    int systems,
    int connections,
    int servers,
    int databases,
    int schemas,
    int dataObjects,
    int inferredRelationships,
    int storedRelationships,
    int editors,
    int editorRegistryEntries,
    int profiles,
    int profileRegistryEntries,
    int roles,
    int batchJobs
) {
}
