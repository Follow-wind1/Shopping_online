package com.snow.trade.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 用户服务的入参出参定义。
 */
public class Dtos {

    public record RegisterReq(
            @NotBlank(message = "用户名不能为空")
            @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "用户名为 4-20 位字母、数字或下划线")
            String username,
            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 20, message = "密码长度为 6-20 位")
            String password,
            @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
            String phone,
            @Size(max = 20, message = "昵称最长 20 个字符")
            String nickname) {
    }

    public record LoginReq(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password) {
    }

    public record LoginResp(String token, UserView user) {
    }

    public record UserView(Long id, String username, String nickname, String phone, Integer role, String roleName, Integer status) {
    }

    public record ProfileReq(
            @Size(max = 50, message = "昵称最长 50 个字符") String nickname,
            @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone) {
    }

    public record PasswordReq(
            @NotBlank(message = "原密码不能为空") String oldPassword,
            @NotBlank(message = "新密码不能为空") @Size(min = 6, max = 20, message = "密码长度为 6-20 位") String newPassword) {
    }

    public record AddressReq(
            @NotBlank(message = "收货人不能为空") String receiver,
            @NotBlank(message = "手机号不能为空") @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") String phone,
            @NotBlank(message = "所在地区不能为空") String region,
            @NotBlank(message = "详细地址不能为空") String detail,
            Boolean isDefault) {
    }

    public record ApplyReq(
            @NotBlank(message = "企业名称不能为空") String companyName,
            @NotBlank(message = "营业执照号不能为空") String licenseNo,
            @NotBlank(message = "联系电话不能为空") @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确") String contactPhone) {
    }

    public record ReviewReq(boolean approve, String reason) {
    }

    public record ApplicationView(Long id, Long userId, String username, String companyName, String licenseNo,
                                  String contactPhone, Integer status, String statusName, String rejectReason,
                                  String submittedAt, String reviewedAt) {
    }
}
