package cn.veshu.template.module.system.tenant.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 租户视图对象。
 */
@Data
@Schema(description = "租户信息")
public class TenantVO {

    private Long id;
    private String tenantCode;
    private String tenantName;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
