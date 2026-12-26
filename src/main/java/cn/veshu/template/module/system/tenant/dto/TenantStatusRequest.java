package cn.veshu.template.module.system.tenant.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改租户状态请求。
 */
@Data
@Schema(description = "修改租户状态请求")
public class TenantStatusRequest {

    @Schema(description = "状态：0 禁用，1 启用", example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
