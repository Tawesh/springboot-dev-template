package cn.veshu.template.module.auth.controller;

import cn.veshu.template.common.annotation.NoAuth;
import cn.veshu.template.common.api.Result;
import cn.veshu.template.common.util.ServletUtils;
import cn.veshu.template.module.auth.dto.AuthUserVO;
import cn.veshu.template.module.auth.dto.LoginRequest;
import cn.veshu.template.module.auth.dto.LoginResponse;
import cn.veshu.template.module.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Tag(name = "01. 认证")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @NoAuth
    @Operation(summary = "登录")
    @SecurityRequirements
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        return Result.ok(authService.login(request, ServletUtils.getClientIp(servletRequest)));
    }

    @Operation(summary = "登出")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public Result<AuthUserVO> me() {
        return Result.ok(authService.currentUser());
    }
}
