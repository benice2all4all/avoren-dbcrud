package com.avoren.crud;

public record RuntimeMutationAuditQuery(
    String editorId,
    CrudMutationType mutationType,
    Boolean executed,
    Boolean simulated,
    int limit
) {
}
