package com.dsc5003.fooddelivery.common;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;

/**
 * Opaque keyset cursor: Base64URL(epochMilli + ":" + id).
 * The tuple is required because order_time is second-precision and many orders share a second.
 */
public final class CursorCodec {

    private static final ZoneId ZONE = ZoneId.systemDefault();

    private CursorCodec() {
    }

    public static String encode(LocalDateTime orderTime, Long id) {
        long millis = orderTime.atZone(ZONE).toInstant().toEpochMilli();
        String raw = millis + ":" + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static Cursor decode(String cursor) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(":", -1);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid cursor");
            }
            long millis = Long.parseLong(parts[0]);
            long id = Long.parseLong(parts[1]);
            LocalDateTime orderTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZONE);
            return new Cursor(orderTime, id);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid cursor", ex);
        }
    }

    public record Cursor(LocalDateTime orderTime, Long id) {
    }
}
