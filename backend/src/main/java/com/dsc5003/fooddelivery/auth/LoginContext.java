package com.dsc5003.fooddelivery.auth;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;

public final class LoginContext {

    private static final ThreadLocal<AuthUser> HOLDER = new ThreadLocal<>();

    private LoginContext() {
    }

    public static void set(AuthUser user) {
        HOLDER.set(user);
    }

    public static AuthUser get() {
        return HOLDER.get();
    }

    public static Long userId() {
        AuthUser user = HOLDER.get();
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user.id();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
