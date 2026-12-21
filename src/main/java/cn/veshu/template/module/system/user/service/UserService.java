package cn.veshu.template.module.system.user.service;

import cn.veshu.template.common.api.PageResult;
import cn.veshu.template.module.system.user.dto.UserCreateRequest;
import cn.veshu.template.module.system.user.dto.UserPasswordRequest;
import cn.veshu.template.module.system.user.dto.UserQuery;
import cn.veshu.template.module.system.user.dto.UserUpdateRequest;
import cn.veshu.template.module.system.user.vo.UserVO;

/**
 * 用户服务接口。
 */
public interface UserService {

    PageResult<UserVO> page(UserQuery query);

    UserVO detail(Long id);

    Long create(UserCreateRequest request);

    void update(Long id, UserUpdateRequest request);

    void delete(Long id);

    void resetPassword(Long id, UserPasswordRequest request);

    void updateStatus(Long id, Integer status);
}
