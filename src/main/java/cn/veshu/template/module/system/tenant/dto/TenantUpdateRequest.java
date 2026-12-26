package cn.veshu.template.module.system.tenant.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新租户请求。
 */
@Data
@Schema(description = "更新租户请求")
public class TenantUpdateRequest {

    @Schema(description = "租户名称", example = "ACME 公司")
    @NotBlank(message = "租户名称不能为空")
    @Size(max = 64, message = "租户名称长度不能超过 64 位")
    private String tenantName;

    @Schema(description = "备注，传空字符串表示清空")
    @Size(max = 500, message = "备注长度不能超过 500 位")
    private String remark;
}
