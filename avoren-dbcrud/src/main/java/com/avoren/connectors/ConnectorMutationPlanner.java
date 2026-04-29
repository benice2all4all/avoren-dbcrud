package com.avoren.connectors;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.avoren.crud.CrudMutationType;
import com.avoren.metadata.EditorDefinition;
import com.avoren.metadata.FieldDefinition;

@Component
public class ConnectorMutationPlanner {

    public ConnectorMutationPlan plan(
        EditorDefinition editor,
        CrudMutationType mutationType,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        int expectedTargetCount
    ) {
        return switch (mutationType) {
            case CREATE -> createPlan(editor, values);
            case UPDATE, BULK_UPDATE -> updatePlan(editor, mutationType, values, matchCriteria, expectedTargetCount);
            case DELETE -> deletePlan(editor, matchCriteria, expectedTargetCount);
        };
    }

    private ConnectorMutationPlan createPlan(EditorDefinition editor, Map<String, Object> values) {
        List<String> orderedFields = orderedFieldNames(editor, values);
        List<Object> parameters = orderedFields.stream().map(values::get).toList();
        String placeholders = orderedFields.stream().map(ignored -> "?").reduce((left, right) -> left + ", " + right).orElse("");
        String sql = "insert into " + editor.baseObject()
            + " (" + String.join(", ", orderedFields) + ") values (" + placeholders + ")";
        return new ConnectorMutationPlan(CrudMutationType.CREATE, editor.baseObject(), sql, List.copyOf(parameters), 1);
    }

    private ConnectorMutationPlan updatePlan(
        EditorDefinition editor,
        CrudMutationType mutationType,
        Map<String, Object> values,
        Map<String, Object> matchCriteria,
        int expectedTargetCount
    ) {
        List<Object> parameters = new ArrayList<>();
        String setClause = orderedFieldNames(editor, values).stream()
            .map(fieldName -> {
                parameters.add(values.get(fieldName));
                return fieldName + " = ?";
            })
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
        String whereClause = criteriaClause(matchCriteria, parameters);
        String sql = "update " + editor.baseObject() + " set " + setClause + " where " + whereClause;
        return new ConnectorMutationPlan(mutationType, editor.baseObject(), sql, List.copyOf(parameters), expectedTargetCount);
    }

    private ConnectorMutationPlan deletePlan(EditorDefinition editor, Map<String, Object> matchCriteria, int expectedTargetCount) {
        List<Object> parameters = new ArrayList<>();
        String sql = "delete from " + editor.baseObject() + " where " + criteriaClause(matchCriteria, parameters);
        return new ConnectorMutationPlan(CrudMutationType.DELETE, editor.baseObject(), sql, List.copyOf(parameters), expectedTargetCount);
    }

    private String criteriaClause(Map<String, Object> matchCriteria, List<Object> parameters) {
        return matchCriteria.entrySet().stream()
            .map(entry -> {
                parameters.add(entry.getValue());
                return entry.getKey() + " = ?";
            })
            .reduce((left, right) -> left + " and " + right)
            .orElseThrow(() -> new IllegalArgumentException("Match criteria cannot be empty for this mutation plan."));
    }

    private List<String> orderedFieldNames(EditorDefinition editor, Map<String, Object> values) {
        List<String> ordered = new ArrayList<>();
        if (editor.fields() != null) {
            for (FieldDefinition field : editor.fields()) {
                if (values.containsKey(field.name())) {
                    ordered.add(field.name());
                }
            }
        }
        for (String fieldName : values.keySet()) {
            if (!ordered.contains(fieldName)) {
                ordered.add(fieldName);
            }
        }
        return List.copyOf(ordered);
    }
}
