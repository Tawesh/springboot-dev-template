package cn.veshu.template.module.auth.service.impl;

import cn.veshu.template.common.constant.AuthConstants;
import cn.veshu.template.common.constant.TenantConstants;
import cn.veshu.template.common.context.LoginUser;
import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.context.UserContext;
import cn.veshu.template.common.enums.CommonStatus;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.common.util.JsonUtils;
import cn.veshu.template.config.properties.JwtProperties;
import cn.veshu.template.module.auth.dto.AuthUserVO;
import cn.veshu.template.module.auth.dto.LoginRequest;
import cn.veshu.template.module.auth.dto.LoginResponse;
import cn.veshu.template.module.auth.service.AuthService;
import cn.veshu.template.module.system.role.mapper.RoleMapper;
import cn.veshu.template.module.system.tenant.entity.SysTenant;
import cn.veshu.template.module.system.tenant.mapper.TenantMapper;
import cn.veshu.template.module.system.user.entity.SysUser;
import cn.veshu.template.module.system.user.mapper.UserMapper;
import cn.veshu.template.security.JwtTokenProvider;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 认证服务实现。
 *
 * <p>登录成功后签发 JWT，并将登录快照写入 Redis；登出或管理员禁用用户时删除 Redis 会话即可立即失效。</p>
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final TenantMapper tenantMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public LoginResponse login(LoginRequest request, String clientIp) {
        String tenantCode = StringUtils.hasText(request.getTenantCode())
                ? request.getTenantCode().trim()
                : TenantConstants.DEFAULT_TENANT_CODE;
        SysTenant tenant = tenantMapper.selectOne(Wrappers.<SysTenant>lambdaQuery()
                .eq(SysTenant::getTenantCode, tenantCode)
                .orderByAsc(SysTenant::getId)
                .last("LIMIT 1"));
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_NOT_FOUND);
        }
        if (tenant.getStatus() == null || tenant.getStatus() != CommonStatus.ENABLED.getCode()) {
            throw new BizException(ErrorCode.TENANT_DISABLED);
        }

        try {
            TenantContext.set(tenant.getId());

            SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getUsername, request.getUsername())
                    .orderByAsc(SysUser::getId)
                    .last("LIMIT 1"));
            if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                throw new BizException(ErrorCode.USERNAME_OR_PASSWORD_ERROR);
            }
            if (user.getStatus() == null || user.getStatus() != CommonStatus.ENABLED.getCode()) {
                throw new BizException(ErrorCode.USER_DISABLED);
            }

            Set<String> roles = new HashSet<>(roleMapper.selectRoleCodesByUserId(user.getId()));
            String tokenId = UUID.randomUUID().toString().replace("-", "");
            LocalDateTime loginTime = LocalDateTime.now();

            LoginUser loginUser = LoginUser.builder()
                    .userId(user.getId())
                    .tenantId(tenant.getId())
                    .tenantCode(tenant.getTenantCode())
                    .username(user.getUsername())
                    .nickname(user.getNickname())
                    .roles(roles)
                    .tokenId(tokenId)
                    .loginTime(loginTime)
                    .build();
            stringRedisTemplate.opsForValue().set(
                    AuthConstants.LOGIN_TOKEN_PREFIX + tokenId,
                    JsonUtils.toJson(loginUser),
                    jwtProperties.getExpire()
            );

            SysUser loginUpdate = new SysUser();
            loginUpdate.setId(user.getId());
            loginUpdate.setLastLoginTime(loginTime);
            loginUpdate.setLastLoginIp(clientIp);
            userMapper.updateById(loginUpdate);

            String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), tokenId);
            AuthUserVO userVO = new AuthUserVO(user.getId(), tenant.getId(), tenant.getTenantCode(),
                    user.getUsername(), user.getNickname(), roles);
            return new LoginResponse(token, "Bearer", jwtProperties.getExpire().toSeconds(), userVO);
        } finally {
            TenantContext.clear();
        }
    }

    @Override
    public void logout() {
        LoginUser loginUser = UserContext.get();
        if (loginUser != null && loginUser.getTokenId() != null) {
            stringRedisTemplate.delete(AuthConstants.LOGIN_TOKEN_PREFIX + loginUser.getTokenId());
        }
    }

    @Override
    public AuthUserVO currentUser() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return new AuthUserVO(loginUser.getUserId(), loginUser.getTenantId(), loginUser.getTenantCode(),
                loginUser.getUsername(), loginUser.getNickname(), loginUser.getRoles());
    }
}
