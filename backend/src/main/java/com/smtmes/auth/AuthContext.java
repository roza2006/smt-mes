package com.smtmes.auth;

/**
 * 当前请求的登录用户。由 AuthInterceptor 在请求开始时写入、结束后清理。
 */
public final class AuthContext {
    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(CurrentUser user) {
        HOLDER.set(user);
    }

    public static CurrentUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static String displayName() {
        CurrentUser user = HOLDER.get();
        return user == null ? null : user.displayName();
    }

    public static String workerNo() {
        CurrentUser user = HOLDER.get();
        return user == null ? null : user.workerNo();
    }

    public static boolean hasRole(String... roles) {
        CurrentUser user = HOLDER.get();
        if (user == null || user.role() == null) {
            return false;
        }
        for (String role : roles) {
            if (role.equals(user.role())) {
                return true;
            }
        }
        return false;
    }
}
