package com.snow.trade.product.client;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * 调用订单服务的内部接口，用于溯源校验与评价前置校验。
 * 订单服务不可用时返回 503，避免把"未校验"当"通过"。
 */
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(@Value("${trade.order-service-url:http://127.0.0.1:8083}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    /** 校验某个订单能否作为该商品的溯源凭证：属于当前用户、已完成、且买的是企业商品。 */
    public Map<String, Object> traceCheck(Long orderId, Long userId) {
        try {
            ApiResult<Map<String, Object>> resp = restClient.get()
                    .uri("/api/order/internal/trace-check?orderId={o}&userId={u}", orderId, userId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return resp == null ? null : resp.getData();
        } catch (Exception e) {
            throw new BizException(503, "订单服务暂不可用，溯源校验稍后再试");
        }
    }

    /** 当前用户可作为溯源凭证的订单（已完成、买的是企业商品）。 */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> traceable(Long userId) {
        try {
            ApiResult<List<Map<String, Object>>> resp = restClient.get()
                    .uri("/api/order/internal/traceable?userId={u}", userId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return resp == null || resp.getData() == null ? List.of() : resp.getData();
        } catch (Exception e) {
            throw new BizException(503, "订单服务暂不可用，溯源订单稍后再试");
        }
    }

    /** 校验订单能否被当前用户评价：属于该用户且已完成。 */
    public boolean reviewable(Long orderId, Long userId) {
        try {
            ApiResult<Boolean> resp = restClient.get()
                    .uri("/api/order/internal/reviewable?orderId={o}&userId={u}", orderId, userId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return resp != null && Boolean.TRUE.equals(resp.getData());
        } catch (Exception e) {
            throw new BizException(503, "订单服务暂不可用，评价稍后再试");
        }
    }
}
