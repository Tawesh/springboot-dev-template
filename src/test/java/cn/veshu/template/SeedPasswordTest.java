package cn.veshu.template;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验种子数据中的管理员密码哈希与文档约定的默认密码一致。
 */
class SeedPasswordTest {

    @Test
    void seedPasswordShouldMatchDefaultPassword() throws Exception {
        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("db/migration/V2__seed_data.sql")) {
            assertNotNull(inputStream, "未找到种子数据脚本");
            String sql = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            Matcher matcher = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}").matcher(sql);
            assertTrue(matcher.find(), "种子数据中未找到 BCrypt 密码");
            assertTrue(new BCryptPasswordEncoder().matches("123456", matcher.group()),
                    "种子管理员密码应为 123456");
        }
    }
}