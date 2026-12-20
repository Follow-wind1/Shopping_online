package com.snow.trade.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 签发与校验，网关与各服务共用同一密钥。
 */
public class JwtUtil {

    private final SecretKey key;
    private final long expireMillis;

    public JwtUtil(String secret, long expireMillis) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireMillis;
    }

    public String create(Long userId, String username, int role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMillis))
                .signWith(key)
                .compact();
    }

    /** 内部回写凭证限定订单、动作和有效期，不能作为用户登录令牌。 */
    public String aftersaleToken(Long orderId, String action) {
        return Jwts.builder().subject("aftersale").claim("action", action).claim("order", orderId.toString())
                .expiration(new Date(System.currentTimeMillis() + 30_000)).signWith(key).compact();
    }

    public void requireAftersale(String token, Long orderId, String action) {
        try {
            Claims c = parse(token);
            if ("aftersale".equals(c.getSubject()) && action.equals(c.get("action"))
                    && orderId.toString().equals(c.get("order"))) return;
        } catch (RuntimeException ignored) {
            // 无效凭证和未授权的调用使用同一错误提示。
        }
        throw new BizException(403, "仅售后服务可以更新订单售后状态");
    }

    /**
     * 解析失败会抛异常，调用方自行决定如何处理。
     */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
