package com.dsc5003.fooddelivery.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CursorCodecTest {

    @Test
    void roundTripKeepsTuple() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 2, 17, 5, 9);
        String cursor = CursorCodec.encode(time, 42L);
        CursorCodec.Cursor decoded = CursorCodec.decode(cursor);
        assertEquals(time, decoded.orderTime());
        assertEquals(42L, decoded.id());
    }

    @Test
    void rejectsMalformedCursor() {
        assertThrows(IllegalArgumentException.class, () -> CursorCodec.decode("not-base64"));
    }
}
