package com.avoren.ddl;

import java.time.Instant;

public record DdlImportJob(
    String id,
    String serverId,
    String databaseId,
    String schemaName,
    String sourceType,
    ImportStatus status,
    boolean autoGenerateEditors,
    int detectedTableCount,
    int detectedViewCount,
    Instant submittedAt,
    String message
) {
}
