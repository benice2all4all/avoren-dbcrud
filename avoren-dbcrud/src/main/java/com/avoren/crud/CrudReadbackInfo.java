package com.avoren.crud;

public record CrudReadbackInfo(
    boolean attempted,
    int returnedRows,
    Integer limit,
    boolean limited,
    String strategy,
    String skippedReason
) {
}
