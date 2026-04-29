package com.avoren.crud;

public record ActionGuardRequest(
    Integer targetCount,
    boolean confirmationProvided,
    String reason,
    boolean approvalGranted
) {
}
