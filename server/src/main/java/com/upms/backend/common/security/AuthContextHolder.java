package com.upms.backend.common.security;

/**
 * 请求级登录用户上下文。必须在 finally 中 clear，避免线程池复用串号。
 */
public final class AuthContextHolder {

    private static final ThreadLocal<AuthContext> HOLDER = new ThreadLocal<>();

    private AuthContextHolder() {
    }

    public static void set(AuthContext context) {
        HOLDER.set(context);
    }

    public static AuthContext get() {
        return HOLDER.get();
    }

    public static Long userIdOrZero() {
        AuthContext context = HOLDER.get();
        return context == null || context.userId() == null ? 0L : context.userId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
