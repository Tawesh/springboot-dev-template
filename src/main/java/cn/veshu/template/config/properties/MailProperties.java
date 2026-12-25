package cn.veshu.template.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 邮件服务与模板配置，对应 application.yml 的 app.mail。
 */
@Data
@ConfigurationProperties(prefix = "app.mail")
public class MailProperties {

    /** 是否启用邮件服务（默认关闭，配置好 SMTP 账号后打开） */
    private boolean enabled = false;

    /** SMTP 服务器地址，QQ 邮箱为 smtp.qq.com */
    private String host = "smtp.qq.com";

    /** SMTP 端口，STARTTLS 推荐 587，SSL 使用 465 */
    private int port = 587;

    /** 协议，默认 smtp */
    private String protocol = "smtp";

    /** SMTP 登录账号（通常是发件邮箱） */
    private String username = "";

    /** SMTP 授权码（QQ 邮箱为授权码，不是登录密码） */
    private String password = "";

    /** 发件人邮箱，留空时回退使用 username */
    private String from = "";

    /** 发件人显示名称 */
    private String fromName = "系统邮件";

    /** 邮件编码 */
    private String defaultEncoding = "UTF-8";

    /** 是否启用 SMTP 认证 */
    private boolean auth = true;

    /** 是否启用 STARTTLS */
    private boolean starttlsEnabled = true;

    /** 是否启用 SSL（使用 465 端口时开启） */
    private boolean sslEnabled = false;

    /** 连接超时（毫秒） */
    private int connectionTimeout = 5000;

    /** 读取超时（毫秒） */
    private int timeout = 5000;

    /** 写入超时（毫秒） */
    private int writeTimeout = 5000;

    /** 模板加载根路径 */
    private String templateLoaderPath = "classpath:/templates/";

    /** 模板文件后缀 */
    private String templateSuffix = ".ftl";

    /** 验证码邮件默认配置 */
    private VerifyCode verifyCode = new VerifyCode();

    @Data
    public static class VerifyCode {

        /** 邮件主题 */
        private String subject = "邮箱验证码";

        /** 模板名称（相对模板根路径） */
        private String template = "mail/verify-code.ftl";

        /** 验证码有效期（分钟），作为模板变量 expireMinutes 的默认值 */
        private int expireMinutes = 5;
    }
}
