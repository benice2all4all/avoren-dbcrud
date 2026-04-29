package com.avoren.metadata;

import java.util.List;
import java.util.Map;

import com.avoren.metadata.enums.GeneratorMode;

public record GeneratorDefinition(
    String id,
    String name,
    String title,
    String systemId,
    String objectName,
    GeneratorMode mode,
    List<GeneratorInputDefinition> inputs,
    String template,
    boolean previewEnabled,
    boolean approvalRequired,
    List<String> allowedRoles,
    Map<String, Object> options,
    String description
) {
}
