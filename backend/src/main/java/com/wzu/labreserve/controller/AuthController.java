package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.dto.AuthDtos;
import com.wzu.labreserve.service.AuthService;
import com.wzu.labreserve.vo.AuthVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证", description = "注册、登录、退出登录、查询当前用户权限")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "注册（默认分配 STUDENT 角色）")
    @PostMapping("/register")
    public Result<AuthVos.RegisterVO> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "登录，返回 JWT 与当前用户角色/权限")
    @PostMapping("/login")
    public Result<AuthVos.LoginVO> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "退出登录（服务端使当前 Token 失效）")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @Operation(summary = "获取当前登录用户的角色与权限列表")
    @GetMapping("/me")
    public Result<AuthVos.CurrentUserVO> me() {
        return Result.ok(authService.currentUser());
    }
}
