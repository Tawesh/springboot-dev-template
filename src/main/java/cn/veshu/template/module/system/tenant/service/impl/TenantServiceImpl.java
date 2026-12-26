package cn.veshu.template.module.system.tenant.service.impl;

import cn.veshu.template.common.api.PageResult;
import cn.veshu.template.common.constant.TenantConstants;
import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.enums.CommonStatus;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.module.system.role.entity.SysRole;
import cn.veshu.template.module.system.role.mapper.RoleMapper;
import cn.veshu.template.module.system.tenant.convert.TenantConverter;
import cn.veshu.template.module.system.tenant.dto.TenantCreateRequest;
import cn.veshu.template.module.system.tenant.dto.TenantQuery;
import cn.veshu.template.module.system.tenant.dto.TenantUpdateRequest;
import cn.veshu.template.module.system.tenant.entity.SysTenant;
import cn.veshu.template.module.system.tenant.mapper.TenantMapper;
import cn.veshu.template.module.system.tenant.service.TenantService;
import cn.veshu.template.module.system.tenant.vo.TenantVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 租户服务实现：租户维护，并在创建租户时初始化默认角色（ADMIN / USER）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

    private final TenantMapper tenantMapper;
    private final RoleMapper roleMapper;
    private final TenantConverter tenantConverter;

    @Override
    public PageResult<TenantVO> page(TenantQuery query) {
        LambdaQueryWrapper<SysTenant> wrapper = Wrappers.<SysTenant>lambdaQuery()
                .like(StringUtils.hasText(query.getTenantCode()), SysTenant::getTenantCode, query.getTenantCode())
                .like(StringUtils.hasText(query.getTenantName()), SysTenant::getTenantName, query.getTenantName())
                .eq(query.getStatus() != null, SysTenant::getStatus, query.getStatus())
                .orderByDesc(SysTenant::getCreateTime);
        Page<SysTenant> page = query.toPage();
        Page<SysTenant> result = tenantMapper.selectPage(page, wrapper);
        List<TenantVO> records = tenantConverter.toVOList(result.getRecords());
        return PageResult.of(result, records);
    }

    @Override
    public TenantVO detail(Long id) {
        return tenantConverter.toVO(requireTenant(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TenantCreateRequest request) {
        String tenantCode = request.getTenantCode().trim();
        Long count = tenantMapper.selectCount(Wrappers.<SysTenant>lambdaQuery()
                .eq(SysTenant::getTenantCode, tenantCode));
        if (count != null && count > 0) {
            throw new BizException(ErrorCode.TENANT_CODE_EXISTS);
        }

        SysTenant tenant = tenantConverter.toEntity(request);
        tenant.setTenantCode(tenantCode);
        tenant.setTenantName(request.getTenantName().trim());
        tenant.setRemark(normalize(request.getRemark()));
        tenant.setStatus(request.getStatus() == null ? CommonStatus.ENABLED.getCode() : request.getStatus());
        tenantMapper.insert(tenant);

        initTenantRoles(tenant.getId());
        log.info("tenant created, id={}, tenantCode={}", tenant.getId(), tenantCode);
        return tenant.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TenantUpdateRequest request) {
        requireTenant(id);
        SysTenant update = new SysTenant();
        update.setId(id);
        update.setTenantName(request.getTenantName().trim());
        update.setRemark(normalize(request.getRemark()));
        tenantMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (!CommonStatus.isValid(status)) {
            throw new BizException("状态只能为 0 或 1");
        }
        requireTenant(id);
        if (Objects.equals(id, TenantConstants.DEFAULT_TENANT_ID)
                && Objects.equals(status, CommonStatus.DISABLED.getCode())) {
            throw new BizException(ErrorCode.TENANT_OPERATION_FORBIDDEN, "内置默认租户不可禁用");
        }
        SysTenant update = new SysTenant();
        update.setId(id);
        update.setStatus(status);
        tenantMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireTenant(id);
        if (Objects.equals(id, TenantConstants.DEFAULT_TENANT_ID)) {
            throw new BizException(ErrorCode.TENANT_OPERATION_FORBIDDEN, "内置默认租户不可删除");
        }
        tenantMapper.deleteById(id);
        log.info("tenant deleted, id={}", id);
    }

    private SysTenant requireTenant(Long id) {
        SysTenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw new BizException(ErrorCode.TENANT_NOT_FOUND);
        }
        return tenant;
    }

    /**
     * 为新租户初始化内置角色，需临时切换到新租户上下文以便租户插件写入正确 tenant_id。
     */
    private void initTenantRoles(Long tenantId) {
        Long previous = TenantContext.get();
        try {
            TenantContext.set(tenantId);
            insertRole("ADMIN", "系统管理员");
            insertRole("USER", "普通用户");
        } finally {
            if (previous == null) {
                TenantContext.clear();
            } else {
                TenantContext.set(previous);
            }
        }
    }

    private void insertRole(String roleCode, String roleName) {
        SysRole role = new SysRole();
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setStatus(CommonStatus.ENABLED.getCode());
        role.setRemark("内置角色");
        roleMapper.insert(role);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
