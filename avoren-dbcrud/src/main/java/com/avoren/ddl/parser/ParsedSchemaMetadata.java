package com.avoren.ddl.parser;

import java.util.List;

public record ParsedSchemaMetadata(
    List<ParsedDataObject> dataObjects
) {
}
