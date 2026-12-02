package com.snow.trade.user.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.user.dto.Dtos;
import com.snow.trade.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * UC-19 修改账号信息（昵称、联系方式、密码）。
 */
@RestController
@RequestMapping("/api/user")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public ApiResult<Dtos.UserView> profile() {
        return ApiResult.ok(userService.me(UserContext.requireUserId()));
    }

    @PutMapping("/profile")
    public ApiResult<Dtos.UserView> updateProfile(@Valid @RequestBody Dtos.ProfileReq req) {
        return ApiResult.ok(userService.updateProfile(UserContext.requireUserId(), req));
    }

    @PutMapping("/password")
    public ApiResult<Void> changePassword(@Valid @RequestBody Dtos.PasswordReq req) {
        userService.changePassword(UserContext.requireUserId(), req);
        return ApiResult.ok();
    }
}
