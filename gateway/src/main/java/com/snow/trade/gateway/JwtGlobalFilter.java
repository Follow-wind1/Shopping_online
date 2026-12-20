package com.snow.trade.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.snow.trade.common.ApiResult;
import com.snow.trade.common.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 网关先校验 token，转发时保留原始令牌供下游服务复核。
 */
@Component
public class JwtGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtGlobalFilter.class);

    /** 无需登录即可访问的路径前缀。 */
    private static final List<String> WHITELIST = List.of(
            "/api/user/auth/",
            "/api/user/health",
            "/api/product/health",
            "/api/product/list",
            "/api/product/detail",
            "/api/product/reviews",
            "/api/product/tags",
            "/api/product/by-ids",
            "/api/product/categories",
            "/uploads/",
            "/actuator"
    );

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JwtGlobalFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (path.contains("/internal/")) {
            exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
            return exchange.getResponse().setComplete();
        }
        ServerHttpRequest.Builder builder = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Role");
                });

        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                Long.parseLong(jwtUtil.parse(auth.substring(7)).getSubject());
                return chain.filter(exchange.mutate().request(builder.build()).build());
            } catch (Exception e) {
                log.debug("token 校验失败: {}", e.getMessage());
                if (isWhitelisted(path)) {
                    return chain.filter(exchange.mutate().request(builder.build()).build());
                }
                return unauthorized(exchange, "登录状态已失效，请重新登录");
            }
        }

        if (isWhitelisted(path)) {
            return chain.filter(exchange.mutate().request(builder.build()).build());
        }
        return unauthorized(exchange, "请先登录");
    }

    private boolean isWhitelisted(String path) {
        return WHITELIST.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.OK);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(ApiResult.fail(401, message));
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (Exception e) {
            byte[] bytes = ("{\"code\":401,\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
            return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
        }
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
