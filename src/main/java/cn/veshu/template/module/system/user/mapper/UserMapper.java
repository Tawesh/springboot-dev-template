package cn.veshu.template.module.system.user.mapper;

import cn.veshu.template.module.system.user.entity.SysUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper。
 *
 * <p>常规 CRUD 继承 BaseMapper，单表条件查询使用 Wrappers；复杂多表/统计 SQL 放 mapper XML。</p>
 */
@Mapper
public interface UserMapper extends BaseMapper<SysUser> {
}
