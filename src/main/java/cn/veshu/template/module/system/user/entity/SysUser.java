package cn.veshu.template.module.system.user.entity;

import cn.veshu.template.common.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 系统用户。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    private String username;

    /** BCrypt 密文，禁止返回给前端 */
    @JsonIgnore
    private String password;

    private String nickname;
    private String email;
    private String phone;

    /** 0 禁用，1 启用 */
    private Integer status;

    private LocalDateTime lastLoginTime;
    private String lastLoginIp;
    private String remark;
}
