package com.avoren.ddl.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.avoren.ddl.DdlImportRequest;
import com.avoren.metadata.enums.DataObjectType;

@Component
public class SqlServerDdlParser implements DdlParser {

    private static final Pattern CREATE_TABLE_PATTERN = Pattern.compile(
        "create\\s+table\\s+([\\[\\]\\w]+)\\.([\\[\\]\\w]+)\\s*\\((.*?)\\)\\s*;",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern CREATE_VIEW_PATTERN = Pattern.compile(
        "create\\s+view\\s+([\\[\\]\\w]+)\\.([\\[\\]\\w]+)",
        Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean supports(String sourceType) {
        return sourceType != null && sourceType.equalsIgnoreCase("sqlserver");
    }

    @Override
    public ParsedSchemaMetadata parse(DdlImportRequest request) {
        List<ParsedDataObject> objects = new ArrayList<>();
        String ddl = request.ddlText() == null ? "" : request.ddlText();

        Matcher tableMatcher = CREATE_TABLE_PATTERN.matcher(ddl);
        while (tableMatcher.find()) {
            String schemaName = cleanIdentifier(tableMatcher.group(1));
            String tableName = cleanIdentifier(tableMatcher.group(2));
            String body = tableMatcher.group(3);
            objects.add(new ParsedDataObject(
                schemaName,
                tableName,
                DataObjectType.TABLE,
                parseColumns(body)
            ));
        }

        Matcher viewMatcher = CREATE_VIEW_PATTERN.matcher(ddl);
        while (viewMatcher.find()) {
            String schemaName = cleanIdentifier(viewMatcher.group(1));
            String viewName = cleanIdentifier(viewMatcher.group(2));
            objects.add(new ParsedDataObject(
                schemaName,
                viewName,
                DataObjectType.VIEW,
                List.of()
            ));
        }

        return new ParsedSchemaMetadata(List.copyOf(objects));
    }

    private List<ParsedColumn> parseColumns(String body) {
        List<ParsedColumn> columns = new ArrayList<>();
        for (String rawLine : body.split(",")) {
            String line = rawLine.trim();
            if (line.isBlank()) {
                continue;
            }

            String normalized = line.toLowerCase(Locale.ROOT);
            if (normalized.startsWith("constraint") || normalized.startsWith("primary key") || normalized.startsWith("foreign key")) {
                continue;
            }

            String[] parts = line.split("\\s+", 3);
            if (parts.length < 2) {
                continue;
            }

            String name = cleanIdentifier(parts[0]);
            String typePart = parts[1];
            String remainder = parts.length > 2 ? parts[2] : "";

            String baseType = typePart;
            Integer length = null;
            Integer scale = null;

            int parenStart = typePart.indexOf('(');
            if (parenStart >= 0 && typePart.endsWith(")")) {
                baseType = typePart.substring(0, parenStart);
                String params = typePart.substring(parenStart + 1, typePart.length() - 1);
                String[] pieces = params.split(",");
                if (pieces.length > 0) {
                    length = parseIntegerSafe(pieces[0]);
                }
                if (pieces.length > 1) {
                    scale = parseIntegerSafe(pieces[1]);
                }
            }

            boolean nullable = !remainder.toLowerCase(Locale.ROOT).contains("not null");
            boolean primaryKey = remainder.toLowerCase(Locale.ROOT).contains("primary key");
            String defaultValue = extractDefaultValue(remainder);

            columns.add(new ParsedColumn(name, baseType, length, scale, nullable, primaryKey, false, defaultValue));
        }
        return List.copyOf(columns);
    }

    private String extractDefaultValue(String remainder) {
        String normalized = remainder.toLowerCase(Locale.ROOT);
        int idx = normalized.indexOf("default");
        if (idx < 0) {
            return null;
        }
        return remainder.substring(idx + "default".length()).trim();
    }

    private Integer parseIntegerSafe(String value) {
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String cleanIdentifier(String value) {
        return value.replace("[", "").replace("]", "").trim();
    }
}
