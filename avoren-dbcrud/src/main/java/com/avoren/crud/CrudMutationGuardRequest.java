package com.avoren.crud;

public record CrudMutationGuardRequest(
    Integer targetCount,
    boolean confirmationProvided,
    String reason,
    boolean approvalGranted
) {
}
