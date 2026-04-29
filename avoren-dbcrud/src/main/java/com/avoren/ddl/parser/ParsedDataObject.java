package com.avoren.ddl.parser;

import java.util.List;

import com.avoren.metadata.enums.DataObjectType;

public record ParsedDataObject(
    String schemaName,
    String name,
    DataObjectType type,
    List<ParsedColumn> columns
) {
}
