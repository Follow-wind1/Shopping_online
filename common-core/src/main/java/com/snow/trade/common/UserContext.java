package com.snow.trade.common;

/**
 * 当前请求的用户上下文，由网关注入的请求头解析而来。
 */
public final class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<Integer> ROLE = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId, Integer role) {
        USER_ID.set(userId);
        ROLE.set(role);
    }

    public static Long userId() {
        return USER_ID.get();
    }

    public static Integer role() {
        return ROLE.get();
    }

    public static Long requireUserId() {
        Long id = USER_ID.get();
        if (id == null) {
            throw new BizException(401, "请先登录");
        }
        return id;
    }

    public static void requireAdmin() {
        Integer role = ROLE.get();
        if (role == null || role != 3) {
            throw new BizException(403, "需要平台管理员权限");
        }
    }

    public static void requireStaff() {
        Integer role = ROLE.get();
        if (role == null || (role != 2 && role != 3)) {
            throw new BizException(403, "需要平台客服或管理员权限");
        }
    }

    public static void clear() {
        USER_ID.remove();
        ROLE.remove();
    }
}
