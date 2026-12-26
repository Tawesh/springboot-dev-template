package cn.veshu.template.module.system.tenant.mapper;

import cn.veshu.template.module.system.tenant.entity.SysTenant;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户 Mapper。
 */
@Mapper
public interface TenantMapper extends BaseMapper<SysTenant> {
}
