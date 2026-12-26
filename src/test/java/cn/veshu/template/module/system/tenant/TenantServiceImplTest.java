package cn.veshu.template.module.system.tenant;

import cn.veshu.template.common.constant.TenantConstants;
import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.module.system.role.entity.SysRole;
import cn.veshu.template.module.system.role.mapper.RoleMapper;
import cn.veshu.template.module.system.tenant.convert.TenantConverter;
import cn.veshu.template.module.system.tenant.dto.TenantCreateRequest;
import cn.veshu.template.module.system.tenant.entity.SysTenant;
import cn.veshu.template.module.system.tenant.mapper.TenantMapper;
import cn.veshu.template.module.system.tenant.service.impl.TenantServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

    @Mock
    private TenantMapper tenantMapper;
    @Mock
    private RoleMapper roleMapper;

    private final TenantConverter tenantConverter = Mappers.getMapper(TenantConverter.class);
    private TenantServiceImpl tenantService;

    @BeforeEach
    void setUp() {
        tenantService = new TenantServiceImpl(tenantMapper, roleMapper, tenantConverter);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldCreateTenantAndInitDefaultRolesWithinNewTenantContext() {
        when(tenantMapper.selectCount(any())).thenReturn(0L);
        when(tenantMapper.insert(any(SysTenant.class))).thenAnswer(invocation -> {
            SysTenant tenant = invocation.getArgument(0);
            tenant.setId(50L);
            return 1;
        });
        TenantContext.set(9L);

        TenantCreateRequest request = new TenantCreateRequest();
        request.setTenantCode("acme");
        request.setTenantName("ACME");
        Long id = tenantService.create(request);

        assertEquals(50L, id);
        ArgumentCaptor<SysRole> captor = ArgumentCaptor.forClass(SysRole.class);
        verify(roleMapper, times(2)).insert(captor.capture());
        List<SysRole> roles = captor.getAllValues();
        assertEquals(List.of("ADMIN", "USER"), roles.stream().map(SysRole::getRoleCode).toList());
        // 创建完成后恢复原租户上下文
        assertEquals(9L, TenantContext.get());
    }

    @Test
    void shouldRejectDuplicateTenantCode() {
        when(tenantMapper.selectCount(any())).thenReturn(1L);
        TenantCreateRequest request = new TenantCreateRequest();
        request.setTenantCode("default");
        request.setTenantName("重复");

        BizException ex = assertThrows(BizException.class, () -> tenantService.create(request));

        assertEquals(ErrorCode.TENANT_CODE_EXISTS.getCode(), ex.getCode());
        verify(tenantMapper, never()).insert(any(SysTenant.class));
    }

    @Test
    void shouldForbidDeletingDefaultTenant() {
        SysTenant defaultTenant = new SysTenant();
        defaultTenant.setId(TenantConstants.DEFAULT_TENANT_ID);
        defaultTenant.setTenantCode("default");
        when(tenantMapper.selectById(TenantConstants.DEFAULT_TENANT_ID)).thenReturn(defaultTenant);

        BizException ex = assertThrows(BizException.class, () -> tenantService.delete(TenantConstants.DEFAULT_TENANT_ID));

        assertEquals(ErrorCode.TENANT_OPERATION_FORBIDDEN.getCode(), ex.getCode());
        verify(tenantMapper, never()).deleteById(any(Long.class));
    }
}
