package cn.veshu.template.common.context;

/**
 * 当前请求的登录用户上下文（ThreadLocal）。
 *
 * <p>由认证拦截器在请求开始时写入、请求结束时清理；Service 层可直接读取。</p>
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.getUserId();
    }

    public static String getUsername() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.getUsername();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
