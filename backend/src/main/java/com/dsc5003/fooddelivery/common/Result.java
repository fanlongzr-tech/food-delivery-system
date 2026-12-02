package com.dsc5003.fooddelivery.common;

import java.util.Map;

/**
 * Uniform response envelope: { "code": 0, "message": "ok", "data": ... }.
 */
public record Result<T>(int code, String message, T data) {

    public static <T> Result<T> ok(T data) {
        return new Result<>(ErrorCode.SUCCESS.code(), ErrorCode.SUCCESS.message(), data);
    }

    public static Result<Void> ok() {
        return new Result<>(ErrorCode.SUCCESS.code(), ErrorCode.SUCCESS.message(), null);
    }

    public static <T> Result<T> error(ErrorCode errorCode) {
        return new Result<>(errorCode.code(), errorCode.message(), null);
    }

    public static <T> Result<T> error(ErrorCode errorCode, String message) {
        return new Result<>(errorCode.code(), message, null);
    }

    @SuppressWarnings("unchecked")
    public static <T> Result<T> error(ErrorCode errorCode, String message, Object details) {
        Object data = details == null ? null : Map.of("details", details);
        return new Result<>(errorCode.code(), message, (T) data);
    }
}
