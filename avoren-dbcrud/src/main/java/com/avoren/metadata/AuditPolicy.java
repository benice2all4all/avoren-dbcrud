package com.avoren.metadata;

public record AuditPolicy(
    boolean enabled,
    boolean captureBeforeValues,
    boolean captureAfterValues,
    boolean requireReasonForBulkUpdate,
    boolean requireReasonForDelete
) {
}
