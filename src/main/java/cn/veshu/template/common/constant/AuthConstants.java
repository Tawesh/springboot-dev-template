package cn.veshu.template.common.constant;

/**
 * 认证相关常量。
 */
public final class AuthConstants {

    /** Redis 登录会话 key 前缀：auth:token:{jti} */
    public static final String LOGIN_TOKEN_PREFIX = "auth:token:";

    private AuthConstants() {
    }
}
