package cn.veshu.template.module.system.user.dto;

import cn.veshu.template.common.api.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户分页查询条件")
public class UserQuery extends PageQuery {

    @Schema(description = "用户名，模糊匹配")
    private String username;

    @Schema(description = "昵称，模糊匹配")
    private String nickname;

    @Schema(description = "状态：0 禁用，1 启用")
    private Integer status;
}
