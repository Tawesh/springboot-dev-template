package cn.veshu.template.module.system.tenant.entity;

import cn.veshu.template.common.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_tenant")
public class SysTenant extends BaseEntity {

    /** 租户编码，全局唯一 */
    private String tenantCode;

    /** 租户名称 */
    private String tenantName;

    /** 0 禁用，1 启用 */
    private Integer status;

    private String remark;
}
