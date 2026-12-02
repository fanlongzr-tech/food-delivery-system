package com.dsc5003.fooddelivery.checkout;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Order number derivation (section 5.8.3).
 * UUID idempotency keys become ORD + 32 hex chars; otherwise a timestamp + 6 random digits.
 */
public final class OrderNumbers {

    private static final Pattern HEX32 = Pattern.compile("[0-9a-f]{32}");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private OrderNumbers() {
    }

    public static String fromIdempotencyKey(String key) {
        String hex = key.trim().replace("-", "").toLowerCase(Locale.ROOT);
        if (!HEX32.matcher(hex).matches()) {
            throw new IllegalArgumentException("Idempotency-Key must be a UUID");
        }
        return "ORD" + hex;
    }

    public static String random() {
        return "ORD" + TS.format(LocalDateTime.now())
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
