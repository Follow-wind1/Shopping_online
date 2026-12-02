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

import java.util.List;

/**
 * UC-10 申请成为企业卖家：用户侧的申请与查询（管理员侧见 AdminController）。
 */
@RestController
@RequestMapping("/api/user")
public class SellerController {

    private final UserService userService;

    public SellerController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/seller/apply")
    public ApiResult<Dtos.ApplicationView> apply(@Valid @RequestBody Dtos.ApplyReq req) {
        return ApiResult.ok(userService.applySeller(UserContext.requireUserId(), req));
    }

    @GetMapping("/seller/applications")
    public ApiResult<List<Dtos.ApplicationView>> mine() {
        return ApiResult.ok(userService.myApplications(UserContext.requireUserId()));
    }

}
