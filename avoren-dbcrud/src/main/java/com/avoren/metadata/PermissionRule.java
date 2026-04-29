package com.avoren.metadata;

import com.avoren.metadata.enums.PermissionTargetType;
import com.avoren.metadata.enums.PermissionType;

public record PermissionRule(
    String id,
    String roleId,
    PermissionTargetType targetType,
    String targetId,
    PermissionType permissionType,
    boolean allowed,
    String conditionExpression
) {
}
