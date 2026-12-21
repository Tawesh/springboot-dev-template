package cn.veshu.template.security;

import cn.veshu.template.config.properties.JwtProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtTokenProviderTest {

    @Test
    void shouldCreateAndParseToken() {
        JwtTokenProvider provider = new JwtTokenProvider(properties("unit-test-secret-key-with-at-least-32-bytes"));

        String token = provider.createToken(1L, "admin", "token-id-1");
        Claims claims = provider.parseToken(token);

        assertEquals("1", claims.getSubject());
        assertEquals("admin", claims.get("username", String.class));
        assertEquals("token-id-1", claims.getId());
    }

    @Test
    void shouldRejectSecretShorterThan32Bytes() {
        JwtProperties properties = properties("too-short");
        assertThrows(IllegalStateException.class, () -> new JwtTokenProvider(properties));
    }

    private JwtProperties properties(String secret) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setExpire(Duration.ofMinutes(30));
        return properties;
    }
}
