package com.example.examsystembackend.common.context;

public final class UserContext {

    // 每个请求由一个线程处理，用 ThreadLocal 保存当前登录用户，避免前端伪造用户 ID。
    private static final ThreadLocal<LoginUser> USER_HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        USER_HOLDER.set(loginUser);
    }

    public static LoginUser get() {
        return USER_HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser loginUser = get();
        return loginUser == null ? null : loginUser.getUserId();
    }

    public static String getRole() {
        LoginUser loginUser = get();
        return loginUser == null ? null : loginUser.getRole();
    }

    public static void clear() {
        USER_HOLDER.remove();
    }
}
