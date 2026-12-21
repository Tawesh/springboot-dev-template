package cn.veshu.template.module.system.user.service.impl;

import cn.veshu.template.common.api.PageResult;
import cn.veshu.template.common.context.UserContext;
import cn.veshu.template.common.enums.CommonStatus;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.config.properties.AdminProperties;
import cn.veshu.template.module.system.role.entity.SysRole;
import cn.veshu.template.module.system.role.mapper.RoleMapper;
import cn.veshu.template.module.system.user.dto.UserCreateRequest;
import cn.veshu.template.module.system.user.dto.UserPasswordRequest;
import cn.veshu.template.module.system.user.dto.UserQuery;
import cn.veshu.template.module.system.user.dto.UserUpdateRequest;
import cn.veshu.template.module.system.user.entity.SysUser;
import cn.veshu.template.module.system.user.mapper.UserMapper;
import cn.veshu.template.module.system.user.mapper.UserRoleMapper;
import cn.veshu.template.module.system.user.service.UserService;
import cn.veshu.template.module.system.user.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 用户服务实现。业务校验、事务与结果组装全部位于 Service 层。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    @Override
    public PageResult<UserVO> page(UserQuery query) {
        LambdaQueryWrapper<SysUser> wrapper = Wrappers.<SysUser>lambdaQuery()
                .like(StringUtils.hasText(query.getUsername()), SysUser::getUsername, query.getUsername())
                .like(StringUtils.hasText(query.getNickname()), SysUser::getNickname, query.getNickname())
                .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                .orderByDesc(SysUser::getCreateTime);
        Page<SysUser> page = query.toPage();
        Page<SysUser> result = userMapper.selectPage(page, wrapper);
        List<UserVO> records = result.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(result, records);
    }

    @Override
    public UserVO detail(Long id) {
        SysUser user = requireUser(id);
        UserVO vo = toVO(user);
        vo.setRoleIds(userRoleMapper.selectRoleIdsByUserId(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(UserCreateRequest request) {
        Long count = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, request.getUsername()));
        if (count != null && count > 0) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }

        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(normalize(request.getEmail()));
        user.setPhone(normalize(request.getPhone()));
        user.setRemark(normalize(request.getRemark()));
        user.setStatus(request.getStatus() == null ? CommonStatus.ENABLED.getCode() : request.getStatus());
        userMapper.insert(user);

        bindRoles(user.getId(), request.getRoleIds());
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, UserUpdateRequest request) {
        requireUser(id);

        SysUser update = new SysUser();
        update.setId(id);
        update.setNickname(request.getNickname());
        update.setEmail(normalize(request.getEmail()));
        update.setPhone(normalize(request.getPhone()));
        update.setRemark(normalize(request.getRemark()));
        update.setStatus(request.getStatus());
        userMapper.updateById(update);

        if (request.getRoleIds() != null) {
            bindRoles(id, request.getRoleIds());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysUser user = requireUser(id);
        if (Objects.equals(user.getUsername(), adminProperties.getUsername())) {
            throw new BizException("内置管理员不可删除");
        }
        if (Objects.equals(UserContext.getUserId(), id)) {
            throw new BizException(ErrorCode.CURRENT_USER_OPERATION_FORBIDDEN, "不能删除当前登录用户");
        }
        userMapper.deleteById(id);
        userRoleMapper.deleteByUserId(id);
    }

    @Override
    public void resetPassword(Long id, UserPasswordRequest request) {
        requireUser(id);
        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(update);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (!CommonStatus.isValid(status)) {
            throw new BizException("状态只能为 0 或 1");
        }
        SysUser user = requireUser(id);
        if (Objects.equals(status, CommonStatus.DISABLED.getCode())
                && Objects.equals(user.getUsername(), adminProperties.getUsername())) {
            throw new BizException("内置管理员不可禁用");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        userMapper.updateById(update);
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    private void bindRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.deleteByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        List<Long> distinctRoleIds = roleIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctRoleIds.isEmpty()) {
            return;
        }
        Long validCount = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .in(SysRole::getId, distinctRoleIds)
                .eq(SysRole::getStatus, CommonStatus.ENABLED.getCode()));
        if (validCount == null || validCount != distinctRoleIds.size()) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND);
        }
        userRoleMapper.insertBatch(userId, distinctRoleIds);
    }

    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
