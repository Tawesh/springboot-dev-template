package cn.veshu.template.module.mail.service;

import java.util.Map;

/**
 * 邮件发送能力：支持 FreeMarker 模板渲染与验证码邮件。
 */
public interface MailService {

    /**
     * 使用指定模板发送 HTML 邮件。
     *
     * @param to           收件人邮箱
     * @param subject      邮件主题
     * @param templateName 模板名称，例如 mail/verify-code.ftl（可省略后缀）
     * @param variables    模板变量
     */
    void sendTemplate(String to, String subject, String templateName, Map<String, Object> variables);

    /**
     * 使用默认配置发送验证码邮件。
     *
     * @param to   收件人邮箱
     * @param code 验证码
     */
    void sendVerifyCode(String to, String code);

    /**
     * 使用指定有效期发送验证码邮件。
     *
     * @param to            收件人邮箱
     * @param code          验证码
     * @param expireMinutes 有效期（分钟）
     */
    void sendVerifyCode(String to, String code, int expireMinutes);
}
