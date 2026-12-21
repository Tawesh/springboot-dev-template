package cn.veshu.template.module.system.role.entity;

import cn.veshu.template.common.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统角色。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    /** 角色编码，例如 ADMIN */
    private String roleCode;

    /** 角色名称，例如 系统管理员 */
    private String roleName;

    /** 0 禁用，1 启用 */
    private Integer status;

    private String remark;
}
