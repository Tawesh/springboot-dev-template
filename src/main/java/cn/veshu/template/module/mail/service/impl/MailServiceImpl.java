package cn.veshu.template.module.mail.service.impl;

import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.config.properties.MailProperties;
import cn.veshu.template.module.mail.service.MailService;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UnsupportedEncodingException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 邮件服务实现：渲染 FreeMarker 模板并通过 JavaMailSender 发送 HTML 邮件。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {

    private final JavaMailSender mailSender;
    private final Configuration mailTemplateConfiguration;
    private final MailProperties mailProperties;

    @Override
    public void sendTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        ensureMailReady();
        String recipient = validateRecipient(to);
        if (!StringUtils.hasText(subject)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "邮件主题不能为空");
        }
        String html = renderTemplate(templateName, variables);
        sendHtml(recipient, subject, html);
    }

    @Override
    public void sendVerifyCode(String to, String code) {
        sendVerifyCode(to, code, mailProperties.getVerifyCode().getExpireMinutes());
    }

    @Override
    public void sendVerifyCode(String to, String code, int expireMinutes) {
        if (!StringUtils.hasText(code)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "验证码不能为空");
        }
        int minutes = expireMinutes > 0 ? expireMinutes : mailProperties.getVerifyCode().getExpireMinutes();
        Map<String, Object> variables = new HashMap<>();
        variables.put("code", code);
        variables.put("expireMinutes", minutes);
        sendTemplate(to, mailProperties.getVerifyCode().getSubject(),
                mailProperties.getVerifyCode().getTemplate(), variables);
    }

    private void ensureMailReady() {
        if (!mailProperties.isEnabled()) {
            throw new BizException(ErrorCode.MAIL_DISABLED);
        }
        if (!StringUtils.hasText(resolveFrom())) {
            throw new BizException(ErrorCode.MAIL_NOT_CONFIGURED, "发件人邮箱未配置，请检查 app.mail.from 或 MAIL_FROM");
        }
        if (mailProperties.isAuth() && !StringUtils.hasText(mailProperties.getUsername())) {
            throw new BizException(ErrorCode.MAIL_NOT_CONFIGURED, "SMTP 登录账号未配置，请检查 app.mail.username 或 MAIL_USERNAME");
        }
    }

    private String resolveFrom() {
        return StringUtils.hasText(mailProperties.getFrom())
                ? mailProperties.getFrom()
                : mailProperties.getUsername();
    }

    private String validateRecipient(String to) {
        if (!StringUtils.hasText(to)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "收件人邮箱不能为空");
        }
        String recipient = to.trim();
        try {
            InternetAddress address = new InternetAddress(recipient, true);
            address.validate();
        } catch (AddressException e) {
            throw new BizException(ErrorCode.BAD_REQUEST, "收件人邮箱格式不正确");
        }
        return recipient;
    }

    private String renderTemplate(String templateName, Map<String, Object> variables) {
        if (!StringUtils.hasText(templateName)) {
            throw new BizException(ErrorCode.MAIL_TEMPLATE_RENDER_ERROR, "邮件模板名称不能为空");
        }
        String suffix = mailProperties.getTemplateSuffix();
        String name = StringUtils.hasText(suffix) && !templateName.endsWith(suffix)
                ? templateName + suffix
                : templateName;
        Map<String, Object> model = variables == null ? Collections.emptyMap() : variables;
        try (StringWriter writer = new StringWriter()) {
            Template template = mailTemplateConfiguration.getTemplate(name, mailProperties.getDefaultEncoding());
            template.process(model, writer);
            return writer.toString();
        } catch (IOException | TemplateException e) {
            log.error("mail template render failed, template={}", name, e);
            throw new BizException(ErrorCode.MAIL_TEMPLATE_RENDER_ERROR);
        }
    }

    private void sendHtml(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, mailProperties.getDefaultEncoding());
            if (StringUtils.hasText(mailProperties.getFromName())) {
                helper.setFrom(resolveFrom(), mailProperties.getFromName());
            } else {
                helper.setFrom(resolveFrom());
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("mail sent, to={}, subject={}", maskEmail(to), subject);
        } catch (MailException | MessagingException | UnsupportedEncodingException e) {
            log.error("mail send failed, to={}, subject={}", maskEmail(to), subject, e);
            throw new BizException(ErrorCode.MAIL_SEND_FAILED);
        }
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + (at >= 0 ? email.substring(at) : "");
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
