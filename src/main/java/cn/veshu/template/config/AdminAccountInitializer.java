package cn.veshu.template.config;

import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.enums.CommonStatus;
import cn.veshu.template.config.properties.AdminProperties;
import cn.veshu.template.module.system.role.entity.SysRole;
import cn.veshu.template.module.system.role.mapper.RoleMapper;
import cn.veshu.template.module.system.user.entity.SysUser;
import cn.veshu.template.module.system.user.mapper.UserMapper;
import cn.veshu.template.module.system.user.mapper.UserRoleMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时按 app.admin 配置初始化管理员账号。
 *
 * <p>仅在用户名不存在时创建，已存在则跳过，避免覆盖线上已修改的密码。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {

    private static final String ADMIN_ROLE_CODE = "ADMIN";
    private static final String DEFAULT_PASSWORD = "admin123!";

    private final AdminProperties adminProperties;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (!adminProperties.isEnabled()) {
            log.info("管理员账号自动初始化已关闭（app.admin.enabled=false）");
            return;
        }

        String username = adminProperties.getUsername().trim();
        Long existing = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username));
        if (existing != null && existing > 0) {
            log.info("管理员账号 [{}] 已存在，跳过初始化", username);
            return;
        }

        SysRole adminRole = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, ADMIN_ROLE_CODE)
                .orderByAsc(SysRole::getId)
                .last("LIMIT 1"));
        if (adminRole == null) {
            log.warn("未找到角色 [{}]，跳过管理员账号初始化，请检查 Flyway 种子数据", ADMIN_ROLE_CODE);
            return;
        }

        SysUser admin = new SysUser();
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(adminProperties.getPassword()));
        admin.setNickname(adminProperties.getNickname());
        admin.setEmail("");
        admin.setPhone("");
        admin.setRemark("内置管理员，首次登录后请修改密码");
        admin.setStatus(CommonStatus.ENABLED.getCode());
        userMapper.insert(admin);
        userRoleMapper.insertBatch(admin.getId(), List.of(adminRole.getId()), TenantContext.getTenantId());

        log.info("已初始化管理员账号 [{}]", username);
        if (DEFAULT_PASSWORD.equals(adminProperties.getPassword())) {
            log.warn("当前使用默认管理员密码，请尽快登录后修改，或通过 ADMIN_PASSWORD 环境变量覆盖");
        }
    }
}
