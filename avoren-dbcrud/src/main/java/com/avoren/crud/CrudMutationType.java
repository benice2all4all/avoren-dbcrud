package com.avoren.crud;

import java.util.Locale;

public enum CrudMutationType {
    CREATE,
    UPDATE,
    DELETE,
    BULK_UPDATE;

    public static CrudMutationType fromToken(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Mutation type is required");
        }
        return CrudMutationType.valueOf(value.trim().replace('-', '_').toUpperCase(Locale.ROOT));
    }
}
