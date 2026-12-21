package cn.veshu.template.module.auth.service;

import cn.veshu.template.module.auth.dto.AuthUserVO;
import cn.veshu.template.module.auth.dto.LoginRequest;
import cn.veshu.template.module.auth.dto.LoginResponse;

/**
 * 认证服务接口。
 */
public interface AuthService {

    LoginResponse login(LoginRequest request, String clientIp);

    void logout();

    AuthUserVO currentUser();
}
