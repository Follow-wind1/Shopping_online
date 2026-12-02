package com.snow.trade.gateway;

import com.snow.trade.common.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    /**
     * 网关负责校验 token，各服务共享同一密钥。
     */
    @Bean
    public JwtUtil jwtUtil(@Value("${trade.jwt.secret}") String secret,
                           @Value("${trade.jwt.expire-minutes}") long minutes) {
        return new JwtUtil(secret, minutes * 60_000L);
    }
}
