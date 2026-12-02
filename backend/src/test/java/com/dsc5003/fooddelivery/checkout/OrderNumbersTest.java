package com.dsc5003.fooddelivery.checkout;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderNumbersTest {

    @Test
    void derivesDeterministicNumberFromUuid() {
        String number = OrderNumbers.fromIdempotencyKey("3F2504E0-4F89-11D3-9A0C-0305E82C3301");
        assertEquals(35, number.length());
        assertEquals("ORD3f2504e04f8911d39a0c0305e82c3301", number);
    }

    @Test
    void rejectsNonUuidKeys() {
        assertThrows(IllegalArgumentException.class, () -> OrderNumbers.fromIdempotencyKey("not-a-uuid"));
    }

    @Test
    void randomizedNumberHasExpectedShape() {
        String number = OrderNumbers.random();
        assertTrue(number.matches("ORD\\d{20}"));
        assertEquals(23, number.length());
    }
}
