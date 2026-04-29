package com.avoren.metadata;

import java.util.List;
import java.util.Map;

public record GeneratorExecutionPlan(
    String generatorId,
    Map<String, String> resolvedInputs,
    String previewText,
    List<String> targetObjects,
    boolean approvalRequired,
    boolean executable
) {
}
