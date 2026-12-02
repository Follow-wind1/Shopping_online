package com.snow.trade.user.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.user.dto.Dtos;
import com.snow.trade.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * UC-01 注册 / UC-02 登录。
 */
@RestController
@RequestMapping("/api/user/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ApiResult<Dtos.LoginResp> register(@Valid @RequestBody Dtos.RegisterReq req) {
        return ApiResult.ok(userService.register(req));
    }

    @PostMapping("/login")
    public ApiResult<Dtos.LoginResp> login(@Valid @RequestBody Dtos.LoginReq req) {
        return ApiResult.ok(userService.login(req));
    }

    @GetMapping("/me")
    public ApiResult<Dtos.UserView> me() {
        return ApiResult.ok(userService.me(UserContext.requireUserId()));
    }
}
