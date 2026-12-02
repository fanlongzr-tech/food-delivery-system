package com.dsc5003.fooddelivery.common;

/**
 * Error codes shared by the API contract in docs/partC_technical_design.md (section 5.3).
 */
public enum ErrorCode {

    SUCCESS(0, 200, "ok"),
    BAD_REQUEST(40000, 400, "Bad request"),
    UNAUTHORIZED(40100, 401, "Not logged in"),
    TOKEN_EXPIRED(40101, 401, "Token expired"),
    FORBIDDEN(40300, 403, "Forbidden"),
    NOT_FOUND(40400, 404, "Resource not found"),
    INVALID_STATE(40900, 409, "Invalid order state"),
    DUPLICATE_KEY(40901, 409, "Duplicate key"),
    CART_EMPTY(42200, 422, "Cart is empty"),
    INSUFFICIENT_STOCK(42201, 422, "Insufficient stock"),
    ITEM_OFF_SALE(42202, 422, "Item is off sale"),
    DEADLOCK(50301, 503, "Deadlock or lock wait timeout, please retry"),
    INTERNAL_ERROR(50000, 500, "Internal server error");

    private final int code;
    private final int httpStatus;
    private final String message;

    ErrorCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int code() {
        return code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String message() {
        return message;
    }
}
