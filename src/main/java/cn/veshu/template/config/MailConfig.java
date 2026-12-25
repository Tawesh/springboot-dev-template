package cn.veshu.template.config;

import cn.veshu.template.config.properties.MailProperties;
import freemarker.template.Configuration;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ResourceLoader;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.ui.freemarker.SpringTemplateLoader;
import org.springframework.util.StringUtils;

import java.util.Properties;

/**
 * 邮件服务配置：SMTP 发送器与 FreeMarker 邮件模板引擎。
 */
@org.springframework.context.annotation.Configuration
@EnableConfigurationProperties(MailProperties.class)
public class MailConfig {

    @Bean
    public JavaMailSender javaMailSender(MailProperties properties) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(properties.getHost());
        sender.setPort(properties.getPort());
        sender.setProtocol(properties.getProtocol());
        sender.setDefaultEncoding(properties.getDefaultEncoding());
        if (StringUtils.hasText(properties.getUsername())) {
            sender.setUsername(properties.getUsername());
        }
        if (StringUtils.hasText(properties.getPassword())) {
            sender.setPassword(properties.getPassword());
        }

        String protocol = properties.getProtocol();
        Properties mailProperties = sender.getJavaMailProperties();
        mailProperties.put("mail." + protocol + ".auth", String.valueOf(properties.isAuth()));
        mailProperties.put("mail." + protocol + ".starttls.enable", String.valueOf(properties.isStarttlsEnabled()));
        mailProperties.put("mail." + protocol + ".ssl.enable", String.valueOf(properties.isSslEnabled()));
        mailProperties.put("mail." + protocol + ".connectiontimeout", String.valueOf(properties.getConnectionTimeout()));
        mailProperties.put("mail." + protocol + ".timeout", String.valueOf(properties.getTimeout()));
        mailProperties.put("mail." + protocol + ".writetimeout", String.valueOf(properties.getWriteTimeout()));
        return sender;
    }

    @Bean
    public Configuration mailTemplateConfiguration(MailProperties properties, ResourceLoader resourceLoader) {
        Configuration configuration = new Configuration(Configuration.DEFAULT_INCOMPATIBLE_IMPROVEMENTS);
        configuration.setDefaultEncoding(properties.getDefaultEncoding());
        configuration.setTemplateLoader(new SpringTemplateLoader(resourceLoader, properties.getTemplateLoaderPath()));
        configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        configuration.setLogTemplateExceptions(false);
        configuration.setWrapUncheckedExceptions(true);
        configuration.setFallbackOnNullLoopVariable(false);
        return configuration;
    }
}
