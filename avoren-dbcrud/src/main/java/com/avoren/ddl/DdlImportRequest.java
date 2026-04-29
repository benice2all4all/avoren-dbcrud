package com.avoren.ddl;

public record DdlImportRequest(
    String id,
    String serverId,
    String databaseId,
    String schemaName,
    String sourceType,
    String ddlText,
    boolean autoGenerateEditors
) {
}
