package cn.veshu.template.module.system.tenant.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建租户请求。
 */
@Data
@Schema(description = "创建租户请求")
public class TenantCreateRequest {

    @Schema(description = "租户编码", example = "acme")
    @NotBlank(message = "租户编码不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_-]{2,32}$", message = "租户编码需为 2-32 位字母、数字、下划线或中划线")
    private String tenantCode;

    @Schema(description = "租户名称", example = "ACME 公司")
    @NotBlank(message = "租户名称不能为空")
    @Size(max = 64, message = "租户名称长度不能超过 64 位")
    private String tenantName;

    @Schema(description = "状态：0 禁用，1 启用", example = "1")
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 500, message = "备注长度不能超过 500 位")
    private String remark;
}
