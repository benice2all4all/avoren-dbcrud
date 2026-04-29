package com.avoren.metadata;

import java.util.List;
import java.util.Map;

public record EditorProfile(
    String id,
    String editorId,
    String profileName,
    String title,
    String description,
    Map<String, Object> layout,
    Map<String, Object> fieldOverrides,
    Map<String, Object> actionOverrides,
    List<String> warnings,
    List<String> tabs,
    List<String> relatedPanels
) {
}
