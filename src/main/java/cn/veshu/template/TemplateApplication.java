package cn.veshu.template;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 应用启动类。
 *
 * <p>二次开发时请同步修改：pom.xml 的 groupId/artifactId/name、application.yml 的
 * spring.application.name，以及本类所在包名。推荐直接执行 {@code scripts/init-project.ps1}。</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableTransactionManagement
@MapperScan("cn.veshu.template.module.**.mapper")
public class TemplateApplication {

    public static void main(String[] args) {
        SpringApplication.run(TemplateApplication.class, args);
    }
}
