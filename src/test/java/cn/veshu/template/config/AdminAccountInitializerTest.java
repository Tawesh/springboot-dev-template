package cn.veshu.template.config;

import cn.veshu.template.config.properties.AdminProperties;
import cn.veshu.template.module.system.role.entity.SysRole;
import cn.veshu.template.module.system.role.mapper.RoleMapper;
import cn.veshu.template.module.system.user.entity.SysUser;
import cn.veshu.template.module.system.user.mapper.UserMapper;
import cn.veshu.template.module.system.user.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAccountInitializerTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private RoleMapper roleMapper;
    @Mock
    private UserRoleMapper userRoleMapper;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AdminProperties adminProperties;
    private AdminAccountInitializer initializer;

    @BeforeEach
    void setUp() {
        adminProperties = new AdminProperties();
        initializer = new AdminAccountInitializer(
                adminProperties, userMapper, roleMapper, userRoleMapper, passwordEncoder);
    }

    @Test
    void defaultAdminCredentialsShouldMatchDocumentation() {
        assertEquals("admin", adminProperties.getUsername());
        assertEquals("admin123!", adminProperties.getPassword());
        assertTrue(adminProperties.isEnabled());
    }

    @Test
    void shouldCreateAdminWhenAbsent() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        SysRole role = new SysRole();
        role.setId(1L);
        role.setRoleCode("ADMIN");
        when(roleMapper.selectOne(any())).thenReturn(role);
        when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            user.setId(100L);
            return 1;
        });

        initializer.run(null);

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(captor.capture());
        SysUser created = captor.getValue();
        assertEquals("admin", created.getUsername());
        assertNotNull(created.getPassword());
        assertTrue(passwordEncoder.matches("admin123!", created.getPassword()));
        verify(userRoleMapper).insertBatch(eq(100L), eq(List.of(1L)), eq(1L));
    }

    @Test
    void shouldSkipWhenAdminAlreadyExists() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        initializer.run(null);

        verify(userMapper, never()).insert(any(SysUser.class));
        verify(userRoleMapper, never()).insertBatch(any(), any(), any());
    }

    @Test
    void shouldSkipWhenDisabled() {
        adminProperties.setEnabled(false);

        initializer.run(null);

        verify(userMapper, never()).selectCount(any());
        verify(userMapper, never()).insert(any(SysUser.class));
    }
}