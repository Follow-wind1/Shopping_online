package com.snow.trade.user.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.JwtUtil;
import com.snow.trade.user.dto.Dtos;
import com.snow.trade.user.entity.EnterpriseSellerApplication;
import com.snow.trade.user.entity.User;
import com.snow.trade.user.repo.SellerApplicationRepository;
import com.snow.trade.user.repo.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 账号相关的领域逻辑：注册、登录、资料维护、企业卖家申请与审核。
 */
@Service
public class UserService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserRepository users;
    private final SellerApplicationRepository applications;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UserRepository users, SellerApplicationRepository applications, JwtUtil jwtUtil) {
        this.users = users;
        this.applications = applications;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public Dtos.LoginResp register(Dtos.RegisterReq req) {
        if (users.existsByUsername(req.username())) {
            throw new BizException("用户名已被占用");
        }
        User u = new User();
        u.setUsername(req.username());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setPhone(req.phone());
        u.setNickname(req.nickname() == null || req.nickname().isBlank() ? req.username() : req.nickname().trim());
        u.setRole(0);
        u.setStatus(0);
        users.save(u);
        return login(new Dtos.LoginReq(req.username(), req.password()));
    }

    public Dtos.LoginResp login(Dtos.LoginReq req) {
        User u = users.findByUsername(req.username())
                .orElseThrow(() -> new BizException(401, "用户名或密码错误"));
        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (u.getStatus() != null && u.getStatus() == 1) {
            throw new BizException(403, "账号已被封禁，请联系管理员");
        }
        String token = jwtUtil.create(u.getId(), u.getUsername(), u.getRole());
        return new Dtos.LoginResp(token, toView(u));
    }

    public Dtos.UserView me(Long userId) {
        return toView(require(userId));
    }

    @Transactional
    public Dtos.UserView updateProfile(Long userId, Dtos.ProfileReq req) {
        User u = require(userId);
        if (req.nickname() != null && !req.nickname().isBlank()) {
            u.setNickname(req.nickname().trim());
        }
        if (req.phone() != null) {
            u.setPhone(req.phone());
        }
        u.setUpdatedAt(LocalDateTime.now());
        users.save(u);
        return toView(u);
    }

    @Transactional
    public void changePassword(Long userId, Dtos.PasswordReq req) {
        User u = require(userId);
        if (!encoder.matches(req.oldPassword(), u.getPasswordHash())) {
            throw new BizException("原密码不正确");
        }
        u.setPasswordHash(encoder.encode(req.newPassword()));
        u.setUpdatedAt(LocalDateTime.now());
        users.save(u);
    }

    @Transactional
    public Dtos.ApplicationView applySeller(Long userId, Dtos.ApplyReq req) {
        require(userId);
        var pending = applications.findByUserIdOrderByIdDesc(userId).stream()
                .filter(a -> a.getStatus() == 0)
                .findFirst();
        if (pending.isPresent()) {
            throw new BizException("已有待审核的企业卖家申请，请勿重复提交");
        }
        if (applications.existsByLicenseNo(req.licenseNo())) {
            throw new BizException("该营业执照号已被使用");
        }
        EnterpriseSellerApplication app = new EnterpriseSellerApplication();
        app.setUserId(userId);
        app.setCompanyName(req.companyName());
        app.setLicenseNo(req.licenseNo());
        app.setContactPhone(req.contactPhone());
        app.setStatus(0);
        applications.save(app);
        return toView(app, users.findById(userId).map(User::getUsername).orElse(""));
    }

    public List<Dtos.ApplicationView> myApplications(Long userId) {
        return applications.findByUserIdOrderByIdDesc(userId).stream()
                .map(a -> toView(a, users.findById(userId).map(User::getUsername).orElse("")))
                .toList();
    }

    public List<Dtos.ApplicationView> listApplications(Integer status) {
        List<EnterpriseSellerApplication> list = status == null
                ? applications.findAllByOrderByIdDesc()
                : applications.findByStatusOrderByIdDesc(status);
        return list.stream()
                .map(a -> toView(a, users.findById(a.getUserId()).map(User::getUsername).orElse("")))
                .toList();
    }

    @Transactional
    public Dtos.ApplicationView review(Long applicationId, Dtos.ReviewReq req) {
        EnterpriseSellerApplication app = applications.findById(applicationId)
                .orElseThrow(() -> new BizException("申请不存在"));
        if (app.getStatus() != 0) {
            throw new BizException("该申请已处理，不能重复审核");
        }
        app.setStatus(req.approve() ? 1 : 2);
        app.setRejectReason(req.approve() ? null : (req.reason() == null ? "资质不符" : req.reason()));
        app.setReviewedAt(LocalDateTime.now());
        applications.save(app);
        if (req.approve()) {
            User u = users.findById(app.getUserId()).orElseThrow(() -> new BizException("用户不存在"));
            u.setRole(1);
            u.setUpdatedAt(LocalDateTime.now());
            users.save(u);
        }
        return toView(app, users.findById(app.getUserId()).map(User::getUsername).orElse(""));
    }

    public List<Dtos.UserView> listUsers() {
        return users.findAllByOrderByIdDesc().stream().map(this::toView).toList();
    }

    @Transactional
    public void setUserStatus(Long userId, int status) {
        User u = require(userId);
        if (u.getRole() == 3) {
            throw new BizException("不能封禁管理员账号");
        }
        u.setStatus(status);
        u.setUpdatedAt(LocalDateTime.now());
        users.save(u);
    }

    private User require(Long userId) {
        return users.findById(userId).orElseThrow(() -> new BizException(401, "用户不存在，请重新登录"));
    }

    public Dtos.UserView toView(User u) {
        return new Dtos.UserView(u.getId(), u.getUsername(), u.getNickname(), u.getPhone(),
                u.getRole(), u.roleName(), u.getStatus());
    }

    private Dtos.ApplicationView toView(EnterpriseSellerApplication a, String username) {
        String statusName = switch (a.getStatus()) {
            case 1 -> "已通过";
            case 2 -> "已驳回";
            default -> "待审核";
        };
        return new Dtos.ApplicationView(a.getId(), a.getUserId(), username, a.getCompanyName(), a.getLicenseNo(),
                a.getContactPhone(), a.getStatus(), statusName, a.getRejectReason(),
                a.getSubmittedAt() == null ? null : a.getSubmittedAt().format(FMT),
                a.getReviewedAt() == null ? null : a.getReviewedAt().format(FMT));
    }
}
