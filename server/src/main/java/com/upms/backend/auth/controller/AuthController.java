package com.upms.backend.auth.controller;

import com.upms.backend.auth.dto.LoginRequest;
import com.upms.backend.auth.dto.RefreshRequest;
import com.upms.backend.auth.service.AuthService;
import com.upms.backend.auth.vo.LoginVO;
import com.upms.backend.auth.vo.RefreshVO;
import com.upms.backend.auth.vo.UserInfoVO;
import com.upms.backend.common.api.Result;
import com.upms.backend.common.security.LoginOnly;
import com.upms.backend.system.menu.vo.MenuNodeVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/refresh")
    public Result<RefreshVO> refresh(@Valid @RequestBody RefreshRequest request) {
        return Result.success(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    @LoginOnly
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    @GetMapping("/userinfo")
    @LoginOnly
    public Result<UserInfoVO> userInfo() {
        return Result.success(authService.userInfo());
    }

    @GetMapping("/menus")
    @LoginOnly
    public Result<List<MenuNodeVO>> menus() {
        return Result.success(authService.menus());
    }
}
