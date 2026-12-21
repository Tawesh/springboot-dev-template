package cn.veshu.template.config.properties;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * JWT 配置，对应 application.yml 的 app.jwt。
 */
@Data
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** 签名密钥，长度至少 32 字节；生产环境必须通过环境变量覆盖 */
    @NotBlank
    private String secret;

    /** 登录有效期，同时作为 Redis 会话 TTL */
    private Duration expire = Duration.ofHours(2);

    /** 剩余有效期低于该值时自动续期 */
    private Duration refreshThreshold = Duration.ofMinutes(30);

    /** 请求头名称 */
    private String header = "Authorization";

    /** 请求头前缀 */
    private String prefix = "Bearer ";
}
