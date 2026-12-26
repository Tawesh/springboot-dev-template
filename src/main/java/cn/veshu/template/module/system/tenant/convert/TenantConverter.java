package cn.veshu.template.module.system.tenant.convert;

import cn.veshu.template.module.system.tenant.dto.TenantCreateRequest;
import cn.veshu.template.module.system.tenant.entity.SysTenant;
import cn.veshu.template.module.system.tenant.vo.TenantVO;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * 租户对象转换器。
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TenantConverter {

    TenantVO toVO(SysTenant tenant);

    List<TenantVO> toVOList(List<SysTenant> tenants);

    SysTenant toEntity(TenantCreateRequest request);
}
