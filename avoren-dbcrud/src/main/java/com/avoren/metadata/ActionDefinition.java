package com.avoren.metadata;

import java.util.List;
import java.util.Map;

import com.avoren.metadata.enums.ActionType;

public record ActionDefinition(
    String id,
    String label,
    ActionType actionType,
    boolean requiresConfirmation,
    boolean requiresReason,
    List<String> allowedRoles,
    Map<String, Object> options
) {
}
