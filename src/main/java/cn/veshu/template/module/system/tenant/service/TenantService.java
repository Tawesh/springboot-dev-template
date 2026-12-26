package cn.veshu.template.module.system.tenant.service;

import cn.veshu.template.common.api.PageResult;
import cn.veshu.template.module.system.tenant.dto.TenantCreateRequest;
import cn.veshu.template.module.system.tenant.dto.TenantQuery;
import cn.veshu.template.module.system.tenant.dto.TenantUpdateRequest;
import cn.veshu.template.module.system.tenant.vo.TenantVO;

/**
 * 租户服务接口。
 */
public interface TenantService {

    PageResult<TenantVO> page(TenantQuery query);

    TenantVO detail(Long id);

    Long create(TenantCreateRequest request);

    void update(Long id, TenantUpdateRequest request);

    void updateStatus(Long id, Integer status);

    void delete(Long id);
}
