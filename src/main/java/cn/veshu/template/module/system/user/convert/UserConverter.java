package cn.veshu.template.module.system.user.convert;

import cn.veshu.template.module.system.user.dto.UserCreateRequest;
import cn.veshu.template.module.system.user.entity.SysUser;
import cn.veshu.template.module.system.user.vo.UserVO;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * 用户对象转换器，编译期由 MapStruct 生成实现。
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserConverter {

    UserVO toVO(SysUser user);

    List<UserVO> toVOList(List<SysUser> users);

    SysUser toEntity(UserCreateRequest request);
}
