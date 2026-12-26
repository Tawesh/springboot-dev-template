package cn.veshu.template.module.system.tenant.dto;

import cn.veshu.template.common.api.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "租户分页查询条件")
public class TenantQuery extends PageQuery {

    @Schema(description = "租户编码，模糊匹配")
    private String tenantCode;

    @Schema(description = "租户名称，模糊匹配")
    private String tenantName;

    @Schema(description = "状态：0 禁用，1 启用")
    private Integer status;
}
