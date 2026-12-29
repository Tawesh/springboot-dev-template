package cn.veshu.template.module.system.role.mapper;

import cn.veshu.template.module.system.role.entity.SysRole;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色 Mapper。
 *
 * <p>常规 CRUD 继承 BaseMapper；多表关联查询见 {@code resources/mapper/system/RoleMapper.xml}。</p>
 */
@Mapper
public interface RoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询用户拥有的启用状态角色编码（多表关联，XML 自定义 SQL）。
     */
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
