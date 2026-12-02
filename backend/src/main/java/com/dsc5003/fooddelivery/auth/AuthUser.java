package com.dsc5003.fooddelivery.auth;

public record AuthUser(Long id, String role, String username) {

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
}
