package com.avoren.metadata;

import java.util.List;

import com.avoren.metadata.enums.GeneratorStatus;

public record GeneratorRegistryEntry(
    String id,
    String generatorKey,
    String title,
    String systemId,
    String objectName,
    String owner,
    GeneratorStatus status,
    List<String> tags,
    String description
) {
}
