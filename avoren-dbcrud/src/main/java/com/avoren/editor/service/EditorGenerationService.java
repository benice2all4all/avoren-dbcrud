package com.avoren.editor.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.avoren.ddl.service.SchemaInventoryService;
import com.avoren.metadata.ActionDefinition;
import com.avoren.metadata.service.MetadataCatalogService;
import com.avoren.metadata.AuditPolicy;
import com.avoren.metadata.DataObjectDefinition;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.EditorRegistryEntry;
import com.avoren.metadata.FieldDefinition;
import com.avoren.metadata.enums.ActionType;
import com.avoren.metadata.enums.EditorStatus;
import com.avoren.metadata.enums.ObjectType;
import com.avoren.metadata.enums.WidgetType;

@Service
public class EditorGenerationService {

    private final SchemaInventoryService schemaInventoryService;
    private final MetadataCatalogService metadataCatalogService;
    private final EditorRegistryService editorRegistryService;

    public EditorGenerationService(SchemaInventoryService schemaInventoryService, MetadataCatalogService metadataCatalogService, EditorRegistryService editorRegistryService) {
        this.schemaInventoryService = schemaInventoryService;
        this.metadataCatalogService = metadataCatalogService;
        this.editorRegistryService = editorRegistryService;
    }

    public EditorDefinition recommendEditor(String dataObjectId) {
        DataObjectDefinition object = schemaInventoryService.findDataObject(dataObjectId);
        if (object == null) {
            return null;
        }

        List<FieldDefinition> fields = object.columns().stream()
            .map(column -> new FieldDefinition(
                column.id(),
                column.name(),
                humanize(column.name()),
                column.name(),
                column.nativeType(),
                column.nullable(),
                !column.primaryKey(),
                !column.nullable() && !column.primaryKey(),
                true,
                true,
                inferWidget(column.nativeType(), column.primaryKey()),
                List.of(),
                List.of(),
                List.of()
            ))
            .toList();

        return new EditorDefinition(
            "editor:" + dataObjectId,
            humanize(object.name()),
            object.schemaId(),
            object.name(),
            object.type().name().equals("VIEW") ? ObjectType.VIEW : ObjectType.TABLE,
            object.columns().stream().filter(col -> col.primaryKey()).map(col -> col.name()).toList(),
            object.columns().stream().filter(col -> col.primaryKey()).map(col -> col.name()).toList(),
            Map.of(),
            object.type().name().equals("TABLE"),
            object.type().name().equals("TABLE"),
            false,
            object.type().name().equals("TABLE"),
            new AuditPolicy(true, false, true, true, true),
            "PER_OBJECT",
            fields,
            List.of(),
            List.of(
                new ActionDefinition("save", "Save", ActionType.UPDATE, false, false, List.of(), Map.of()),
                new ActionDefinition("bulk-update", "Bulk Update", ActionType.BULK_UPDATE, true, true, List.of(), Map.of())
            ),
            List.of()
        );
    }

    public EditorDefinition acceptRecommendedEditor(String dataObjectId) {
        EditorDefinition recommendation = recommendEditor(dataObjectId);
        if (recommendation == null) {
            return null;
        }

        EditorDefinition saved = metadataCatalogService.saveEditor(recommendation);
        editorRegistryService.save(new EditorRegistryEntry(
            saved.id(),
            buildEditorKey(saved),
            saved.name(),
            saved.systemId(),
            saved.systemId(),
            saved.baseObject(),
            "maintenance",
            "system",
            EditorStatus.ACTIVE,
            List.of("generated", "default"),
            "Auto-generated from schema metadata"
        ));
        return saved;
    }

    private String buildEditorKey(EditorDefinition definition) {
        return (definition.systemId().replace(':', '.') + "." + definition.baseObject() + ".maintenance").toLowerCase();
    }

    private WidgetType inferWidget(String nativeType, boolean primaryKey) {
        if (primaryKey) {
            return WidgetType.READ_ONLY;
        }

        String type = nativeType == null ? "" : nativeType.toLowerCase();
        if (type.contains("date") && !type.contains("time")) {
            return WidgetType.DATE;
        }
        if (type.contains("time")) {
            return WidgetType.DATETIME;
        }
        if (type.contains("decimal") || type.contains("numeric")) {
            return WidgetType.DECIMAL;
        }
        if (type.contains("int") || type.contains("bigint") || type.contains("smallint")) {
            return WidgetType.NUMBER;
        }
        if (type.contains("bit") || type.contains("boolean")) {
            return WidgetType.CHECKBOX;
        }
        if (type.contains("text") || type.contains("clob")) {
            return WidgetType.TEXTAREA;
        }
        return WidgetType.TEXT;
    }

    private String humanize(String value) {
        return value == null ? "" : value.replace('_', ' ').trim();
    }
}
