package cn.veshu.template.common.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * 登录用户快照，缓存于 Redis，并由认证拦截器写入 {@link UserContext}。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long tenantId;
    private String tenantCode;
    private String username;
    private String nickname;
    /** 角色编码集合，例如 ADMIN */
    private Set<String> roles;
    /** 当前 token 的 jti，用于登出时删除 Redis 会话 */
    private String tokenId;
    private LocalDateTime loginTime;
}
