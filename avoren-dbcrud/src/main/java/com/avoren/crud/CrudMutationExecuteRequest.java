package com.avoren.crud;

import java.util.Map;

public record CrudMutationExecuteRequest(
    Integer targetCount,
    boolean confirmationProvided,
    boolean approvalGranted,
    String reason,
    Map<String, Object> values,
    Map<String, Object> matchCriteria
) {

    public CrudMutationGuardRequest toGuardRequest() {
        return new CrudMutationGuardRequest(targetCount, confirmationProvided, reason, approvalGranted);
    }
}
