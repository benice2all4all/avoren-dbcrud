package com.avoren.crud;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RuntimeMutationAuditEntryView(
    Long id,
    Instant createdAt,
    String editorId,
    CrudMutationType mutationType,
    boolean executed,
    boolean simulated,
    int targetCount,
    String objectName,
    String connectorType,
    String transactionPolicy,
    String sqlPreview,
    Map<String, Object> values,
    Map<String, Object> matchCriteria,
    List<String> warnings,
    String auditMessage
) {
}
