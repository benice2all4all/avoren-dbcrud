package com.avoren.metadata;

import java.util.List;

public record SchemaInventory(
    List<ServerDefinition> servers,
    List<DatabaseDefinition> databases,
    List<SchemaDefinition> schemas,
    List<DataObjectDefinition> dataObjects
) {
}
