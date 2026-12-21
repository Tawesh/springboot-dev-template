package cn.veshu.template.config.properties;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * 初始管理员账号配置，对应 application.yml 的 app.admin。
 *
 * <p>应用启动时，若配置的用户名不存在，则按此配置自动创建管理员账号并绑定 ADMIN 角色；
 * 若账号已存在则跳过，不会覆盖已修改的密码。</p>
 */
@Data
@Validated
@ConfigurationProperties(prefix = "app.admin")
public class AdminProperties {

    /** 是否在启动时自动初始化管理员账号 */
    private boolean enabled = true;

    /** 管理员用户名 */
    @NotBlank
    private String username = "admin";

    /** 管理员初始密码（仅首次创建时使用） */
    @NotBlank
    private String password = "admin123!";

    /** 管理员昵称 */
    private String nickname = "系统管理员";
}
