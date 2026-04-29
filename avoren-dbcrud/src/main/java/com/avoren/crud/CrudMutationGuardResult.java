package com.avoren.crud;

import java.util.List;

public record CrudMutationGuardResult(
    String editorId,
    CrudMutationType mutationType,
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
