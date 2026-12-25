package cn.veshu.template.module.mail;

import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.config.MailConfig;
import cn.veshu.template.config.properties.MailProperties;
import cn.veshu.template.module.mail.service.MailService;
import cn.veshu.template.module.mail.service.impl.MailServiceImpl;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    private MailProperties mailProperties;
    private MailService mailService;

    @BeforeEach
    void setUp() {
        mailProperties = new MailProperties();
        mailProperties.setEnabled(true);
        mailProperties.setUsername("sender@qq.com");
        mailProperties.setFrom("sender@qq.com");
        mailProperties.setFromName("测试系统");
        var configuration = new MailConfig().mailTemplateConfiguration(mailProperties, new DefaultResourceLoader());
        mailService = new MailServiceImpl(mailSender, configuration, mailProperties);
    }

    @Test
    void shouldRenderTemplateAndSendVerifyCodeMail() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        mailService.sendVerifyCode("receiver@qq.com", "482913");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertEquals("邮箱验证码", sent.getSubject());
        assertEquals("receiver@qq.com", sent.getAllRecipients()[0].toString());
        assertTrue(sent.getFrom()[0].toString().contains("sender@qq.com"));
    }

    @Test
    void shouldRejectWhenMailDisabled() {
        mailProperties.setEnabled(false);

        BizException ex = assertThrows(BizException.class,
                () -> mailService.sendVerifyCode("receiver@qq.com", "482913"));

        assertEquals(ErrorCode.MAIL_DISABLED.getCode(), ex.getCode());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void shouldRejectWhenSenderNotConfigured() {
        mailProperties.setFrom("");
        mailProperties.setUsername("");

        BizException ex = assertThrows(BizException.class,
                () -> mailService.sendVerifyCode("receiver@qq.com", "482913"));

        assertEquals(ErrorCode.MAIL_NOT_CONFIGURED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectInvalidRecipient() {
        BizException ex = assertThrows(BizException.class,
                () -> mailService.sendVerifyCode("not-an-email", "482913"));

        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
    }

    @Test
    void shouldWrapMailSendFailure() {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("smtp error")).when(mailSender).send(any(MimeMessage.class));

        BizException ex = assertThrows(BizException.class,
                () -> mailService.sendVerifyCode("receiver@qq.com", "482913"));

        assertEquals(ErrorCode.MAIL_SEND_FAILED.getCode(), ex.getCode());
    }

    @Test
    void shouldFailWhenTemplateMissing() {
        BizException ex = assertThrows(BizException.class,
                () -> mailService.sendTemplate("receiver@qq.com", "主题", "mail/not-exists.ftl", Map.of()));

        assertEquals(ErrorCode.MAIL_TEMPLATE_RENDER_ERROR.getCode(), ex.getCode());
    }
}
