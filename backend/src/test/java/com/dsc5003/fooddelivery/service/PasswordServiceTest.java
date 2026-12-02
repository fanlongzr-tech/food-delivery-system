package com.dsc5003.fooddelivery.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService();

    @Test
    void acceptsSeedMd5Password() {
        assertTrue(passwordService.matches("123456", "e10adc3949ba59abbe56e057f20f883e"));
        assertFalse(passwordService.matches("wrong", "e10adc3949ba59abbe56e057f20f883e"));
    }

    @Test
    void bcryptRoundTrip() {
        String hash = passwordService.encode("secret123");
        assertTrue(passwordService.isBcrypt(hash));
        assertTrue(passwordService.matches("secret123", hash));
        assertFalse(passwordService.matches("secret124", hash));
    }
}
