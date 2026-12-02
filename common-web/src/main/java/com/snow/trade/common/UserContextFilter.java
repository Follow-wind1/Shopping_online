package com.snow.trade.common;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 把网关注入的 X-User-Id / X-User-Role 解析到 UserContext。
 * 正常链路里鉴权在网关完成；直接用端口访问服务（本地调试/单测）时，
 * 退化为自行解析 Authorization: Bearer，保证两种方式行为一致。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class UserContextFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public UserContextFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String uid = request.getHeader("X-User-Id");
            String role = request.getHeader("X-User-Role");
            if (uid != null && !uid.isBlank()) {
                UserContext.set(Long.valueOf(uid), role == null || role.isBlank() ? 0 : Integer.valueOf(role));
            } else {
                String token = bearerToken(request);
                if (token != null) {
                    try {
                        Claims claims = jwtUtil.parse(token);
                        UserContext.set(
                                Long.valueOf(claims.getSubject()),
                                claims.get("role", Integer.class) == null ? 0 : claims.get("role", Integer.class));
                    } catch (Exception ignored) {
                        // 解析失败按未登录处理，由控制器的 requireUserId 统一抛出 401
                    }
                }
            }
            chain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }

    private String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            return token.isEmpty() ? null : token;
        }
        return null;
    }
}
