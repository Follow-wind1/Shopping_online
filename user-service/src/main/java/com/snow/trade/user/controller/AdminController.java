package com.snow.trade.user.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.user.dto.Dtos;
import com.snow.trade.user.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台管理员侧：审核企业卖家申请、查看用户、封禁/解封。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/seller/applications")
    public ApiResult<List<Dtos.ApplicationView>> applications(@RequestParam(required = false) Integer status) {
        UserContext.requireAdmin();
        return ApiResult.ok(userService.listApplications(status));
    }

    @PostMapping("/seller/applications/{id}/review")
    public ApiResult<Dtos.ApplicationView> review(@PathVariable Long id, @RequestBody Dtos.ReviewReq req) {
        UserContext.requireAdmin();
        return ApiResult.ok(userService.review(id, req));
    }

    @GetMapping("/users")
    public ApiResult<List<Dtos.UserView>> users() {
        UserContext.requireAdmin();
        return ApiResult.ok(userService.listUsers());
    }

    @PostMapping("/users/{id}/status")
    public ApiResult<Void> setStatus(@PathVariable Long id, @RequestParam int status) {
        UserContext.requireAdmin();
        userService.setUserStatus(id, status);
        return ApiResult.ok();
    }
}
