package com.avoren.metadata;

import java.util.List;

public record MetadataCatalog(
    List<SystemDefinition> systems,
    List<ConnectionReference> connections,
    List<EditorDefinition> editors,
    List<EditorProfile> profiles,
    List<RoleDefinition> roles,
    List<BatchJobDefinition> batchJobs
) {
}
