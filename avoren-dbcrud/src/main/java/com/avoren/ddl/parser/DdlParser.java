package com.avoren.ddl.parser;

import com.avoren.ddl.DdlImportRequest;

public interface DdlParser {

    boolean supports(String sourceType);

    ParsedSchemaMetadata parse(DdlImportRequest request);
}
