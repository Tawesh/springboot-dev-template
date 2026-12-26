package cn.veshu.template.security;

import cn.veshu.template.common.annotation.NoAuth;
import cn.veshu.template.common.annotation.RequireRole;
import cn.veshu.template.common.constant.AuthConstants;
import cn.veshu.template.common.context.LoginUser;
import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.context.UserContext;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.common.util.JsonUtils;
import cn.veshu.template.config.properties.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 认证与角色拦截器。
 *
 * <p>校验流程：解析 JWT → 查询 Redis 会话 → 写入 UserContext → 校验 @RequireRole。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        if (handlerMethod.hasMethodAnnotation(NoAuth.class)
                || handlerMethod.getBeanType().isAnnotationPresent(NoAuth.class)) {
            return true;
        }

        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        Claims claims;
        try {
            claims = jwtTokenProvider.parseToken(token);
        } catch (ExpiredJwtException e) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        } catch (JwtException | IllegalArgumentException e) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录凭证无效");
        }

        String tokenId = claims.getId();
        if (!StringUtils.hasText(tokenId)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        String cacheKey = AuthConstants.LOGIN_TOKEN_PREFIX + tokenId;
        String cachedUser = stringRedisTemplate.opsForValue().get(cacheKey);
        if (!StringUtils.hasText(cachedUser)) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }

        LoginUser loginUser;
        try {
            loginUser = JsonUtils.fromJson(cachedUser, LoginUser.class);
        } catch (RuntimeException e) {
            log.warn("登录缓存解析失败，已清除该会话, key={}", cacheKey, e);
            stringRedisTemplate.delete(cacheKey);
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        refreshSessionIfNeeded(cacheKey);
        checkRole(handlerMethod, loginUser);

        UserContext.set(loginUser);
        TenantContext.set(loginUser.getTenantId());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
        TenantContext.clear();
    }

    private void refreshSessionIfNeeded(String cacheKey) {
        Long ttl = stringRedisTemplate.getExpire(cacheKey, TimeUnit.SECONDS);
        long threshold = jwtProperties.getRefreshThreshold().getSeconds();
        if (ttl != null && ttl >= 0 && ttl < threshold) {
            stringRedisTemplate.expire(cacheKey, jwtProperties.getExpire());
        }
    }

    private void checkRole(HandlerMethod handlerMethod, LoginUser loginUser) {
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole == null || requireRole.value().length == 0) {
            return;
        }
        Set<String> roles = loginUser.getRoles() == null ? Set.of() : loginUser.getRoles();
        boolean matched = requireRole.requireAll()
                ? roles.containsAll(Arrays.asList(requireRole.value()))
                : Arrays.stream(requireRole.value()).anyMatch(roles::contains);
        if (!matched) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(jwtProperties.getHeader());
        if (!StringUtils.hasText(header)) {
            return null;
        }
        String prefix = jwtProperties.getPrefix();
        if (StringUtils.hasText(prefix) && header.startsWith(prefix)) {
            return header.substring(prefix.length()).trim();
        }
        return header.trim();
    }
}