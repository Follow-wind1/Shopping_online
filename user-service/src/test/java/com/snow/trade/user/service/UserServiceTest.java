package com.snow.trade.user.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.JwtUtil;
import com.snow.trade.user.dto.Dtos;
import com.snow.trade.user.entity.User;
import com.snow.trade.user.repo.SellerApplicationRepository;
import com.snow.trade.user.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户服务单元测试：注册、登录与账号状态校验。
 */
class UserServiceTest {

    private UserRepository users;
    private SellerApplicationRepository applications;
    private UserService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        applications = mock(SellerApplicationRepository.class);
        JwtUtil jwt = new JwtUtil("test-secret-key-for-unit-test-0123456789", 60_000);
        service = new UserService(users, applications, jwt);
    }

    @Test
    @DisplayName("注册成功：密码加密存储、默认角色为普通用户、返回可用令牌")
    void register_success() {
        when(users.existsByUsername("alice")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(users.findByUsername("alice")).thenAnswer(inv -> {
            User u = new User();
            u.setId(10L);
            u.setUsername("alice");
            u.setPasswordHash(org.springframework.security.crypto.bcrypt.BCrypt.hashpw(
                    "secret123", org.springframework.security.crypto.bcrypt.BCrypt.gensalt()));
            u.setRole(0);
            u.setStatus(0);
            return Optional.of(u);
        });

        Dtos.LoginResp resp = service.register(new Dtos.RegisterReq("alice", "secret123", "", "小A"));

        assertThat(resp.token()).isNotBlank();
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).startsWith("$2");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("secret123");
        assertThat(saved.getValue().getRole()).isZero();
    }

    @Test
    @DisplayName("用户名重复：注册被拒绝且不写库")
    void register_duplicateUsername() {
        when(users.existsByUsername("bob")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new Dtos.RegisterReq("bob", "secret123", "", "小B")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("用户名已被占用");
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("密码错误：登录返回 401 业务码")
    void login_wrongPassword() {
        User u = new User();
        u.setId(1L);
        u.setUsername("alice");
        u.setPasswordHash(org.springframework.security.crypto.bcrypt.BCrypt.hashpw(
                "right-pass", org.springframework.security.crypto.bcrypt.BCrypt.gensalt()));
        u.setRole(0);
        u.setStatus(0);
        when(users.findByUsername("alice")).thenReturn(Optional.of(u));

        assertThatThrownBy(() -> service.login(new Dtos.LoginReq("alice", "wrong-pass")))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(401);
    }

    @Test
    @DisplayName("账号封禁：登录返回 403")
    void login_banned() {
        User u = new User();
        u.setId(2L);
        u.setUsername("banned");
        u.setPasswordHash(org.springframework.security.crypto.bcrypt.BCrypt.hashpw(
                "secret123", org.springframework.security.crypto.bcrypt.BCrypt.gensalt()));
        u.setRole(0);
        u.setStatus(1);
        when(users.findByUsername("banned")).thenReturn(Optional.of(u));

        assertThatThrownBy(() -> service.login(new Dtos.LoginReq("banned", "secret123")))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }
}
