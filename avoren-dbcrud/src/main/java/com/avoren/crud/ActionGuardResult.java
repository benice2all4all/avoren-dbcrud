package com.avoren.crud;

import java.util.List;

public record ActionGuardResult(
    String editorId,
    String actionId,
    String actionType,
    int targetCount,
    boolean allowed,
    boolean confirmationRequired,
    boolean reasonRequired,
    boolean approvalRequired,
    boolean executable,
    List<String> blockingReasons,
    List<String> warnings
) {
}
