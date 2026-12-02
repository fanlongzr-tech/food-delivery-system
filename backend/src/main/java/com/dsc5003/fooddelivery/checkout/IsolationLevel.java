package com.dsc5003.fooddelivery.checkout;

import org.springframework.transaction.TransactionDefinition;

import java.util.Locale;

public enum IsolationLevel {

    DEFAULT(TransactionDefinition.ISOLATION_DEFAULT),
    READ_COMMITTED(TransactionDefinition.ISOLATION_READ_COMMITTED),
    REPEATABLE_READ(TransactionDefinition.ISOLATION_REPEATABLE_READ);

    private final int springValue;

    IsolationLevel(int springValue) {
        this.springValue = springValue;
    }

    public int springValue() {
        return springValue;
    }

    public static IsolationLevel parse(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unknown isolation level '" + value + "'. Use DEFAULT, READ_COMMITTED or REPEATABLE_READ.");
        }
    }
}
