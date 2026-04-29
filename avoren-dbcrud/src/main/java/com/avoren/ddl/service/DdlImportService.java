package com.avoren.ddl.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.avoren.ddl.DdlImportJob;
import com.avoren.ddl.DdlImportRequest;
import com.avoren.ddl.ImportStatus;
import com.avoren.ddl.parser.DdlParser;
import com.avoren.ddl.parser.ParsedDataObject;
import com.avoren.ddl.parser.ParsedSchemaMetadata;
import com.avoren.metadata.ColumnDefinition;
import com.avoren.metadata.DataObjectDefinition;

@Service
public class DdlImportService {

    private final Map<String, DdlImportJob> jobs = new ConcurrentHashMap<>();
    private final List<DdlParser> parsers;
    private final SchemaInventoryService schemaInventoryService;

    public DdlImportService(List<DdlParser> parsers, SchemaInventoryService schemaInventoryService) {
        this.parsers = parsers;
        this.schemaInventoryService = schemaInventoryService;
    }

    public List<DdlImportJob> jobs() {
        List<DdlImportJob> list = new ArrayList<>(jobs.values());
        list.sort(Comparator.comparing(DdlImportJob::submittedAt).reversed());
        return List.copyOf(list);
    }

    public DdlImportJob submit(DdlImportRequest request) {
        DdlParser parser = parsers.stream()
            .filter(candidate -> candidate.supports(request.sourceType()))
            .findFirst()
            .orElse(null);

        if (parser == null) {
            DdlImportJob job = new DdlImportJob(
                request.id(),
                request.serverId(),
                request.databaseId(),
                request.schemaName(),
                request.sourceType(),
                ImportStatus.FAILED,
                request.autoGenerateEditors(),
                0,
                0,
                Instant.now(),
                "No parser registered for source type: " + request.sourceType()
            );
            jobs.put(job.id(), job);
            return job;
        }

        ParsedSchemaMetadata metadata = parser.parse(request);
        metadata.dataObjects().forEach(parsed -> schemaInventoryService.saveDataObject(toDataObject(request, parsed)));

        int tableCount = (int) metadata.dataObjects().stream().filter(obj -> obj.type().name().equals("TABLE")).count();
        int viewCount = (int) metadata.dataObjects().stream().filter(obj -> obj.type().name().equals("VIEW")).count();

        DdlImportJob job = new DdlImportJob(
            request.id(),
            request.serverId(),
            request.databaseId(),
            request.schemaName(),
            request.sourceType(),
            ImportStatus.PARSED,
            request.autoGenerateEditors(),
            tableCount,
            viewCount,
            Instant.now(),
            "DDL parsed into platform metadata"
        );

        jobs.put(job.id(), job);
        return job;
    }

    private DataObjectDefinition toDataObject(DdlImportRequest request, ParsedDataObject parsed) {
        String schemaName = parsed.schemaName() == null || parsed.schemaName().isBlank() ? request.schemaName() : parsed.schemaName();
        String schemaId = request.databaseId() + ":" + schemaName;
        return new DataObjectDefinition(
            request.id() + ":" + schemaName + ":" + parsed.name(),
            schemaId,
            parsed.name(),
            parsed.type(),
            null,
            parsed.columns().stream().map(column -> new ColumnDefinition(
                parsed.name() + ":" + column.name(),
                column.name(),
                column.nativeType(),
                column.length(),
                column.scale(),
                column.nullable(),
                column.primaryKey(),
                column.foreignKey(),
                column.defaultValue()
            )).toList(),
            request.autoGenerateEditors(),
            true
        );
    }
}
