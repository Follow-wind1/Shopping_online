package com.snow.trade.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 各服务共享的 JwtUtil：登录签发、网关注入身份后校验都在同一密钥下完成。
 */
@Configuration
public class JwtConfig {

    @Bean
    public JwtUtil jwtUtil(@Value("${trade.jwt.secret}") String secret,
                           @Value("${trade.jwt.expire-minutes}") long minutes) {
        return new JwtUtil(secret, minutes * 60_000L);
    }
}
