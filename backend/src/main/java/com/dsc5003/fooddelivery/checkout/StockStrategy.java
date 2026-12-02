package com.dsc5003.fooddelivery.checkout;

import java.util.Locale;

public enum StockStrategy {

    NAIVE,
    ATOMIC,
    PESSIMISTIC;

    public static StockStrategy parse(String value) {
        if (value == null || value.isBlank()) {
            return ATOMIC;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unknown stock strategy '" + value + "'. Use naive, atomic or pessimistic.");
        }
    }
}
