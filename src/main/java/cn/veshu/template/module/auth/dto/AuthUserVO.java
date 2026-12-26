package cn.veshu.template.module.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * 登录用户信息。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录用户信息")
public class AuthUserVO {

    private Long id;
    private Long tenantId;
    private String tenantCode;
    private String username;
    private String nickname;
    private Set<String> roles;
}
