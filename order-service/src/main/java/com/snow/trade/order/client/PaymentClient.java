package com.snow.trade.order.client;

import com.snow.trade.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 调用支付服务（模拟外部支付平台）。
 */
@Component
public class PaymentClient {

    private final RestClient client;

    public PaymentClient(@Value("${trade.payment-service-url:http://127.0.0.1:8084}") String baseUrl) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
    }

    /** 返回值是 {code,message,data} 包装，这里只取 data。 */
    @SuppressWarnings("unchecked")
    public Map<String, Object> pay(Long orderId, BigDecimal amount) {
        try {
            Map<String, Object> resp = client.post().uri("/api/pay/platform/pay")
                    .body(Map.of("orderId", orderId, "amount", amount))
                    .retrieve().body(Map.class);
            if (resp == null) {
                return Map.of("success", false);
            }
            Object code = resp.get("code");
            if (code instanceof Number && ((Number) code).intValue() != 0) {
                throw new BizException(400, String.valueOf(resp.getOrDefault("message", "支付失败")));
            }
            Object data = resp.get("data");
            return data instanceof Map ? (Map<String, Object>) data : Map.of("success", false);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(503, "支付服务暂不可用");
        }
    }

    public void refund(Long orderId, BigDecimal amount) {
        try {
            Map<String, Object> resp = client.post().uri("/api/pay/platform/refund")
                    .body(Map.of("orderId", orderId, "amount", amount))
                    .retrieve().body(Map.class);
            if (resp == null) {
                throw new BizException(503, "退款服务返回为空");
            }
            Object code = resp.get("code");
            if (code instanceof Number && ((Number) code).intValue() != 0) {
                throw new BizException(400, String.valueOf(resp.getOrDefault("message", "退款失败")));
            }
            Object data = resp.get("data");
            if (!(data instanceof Map<?, ?> result) || !Boolean.TRUE.equals(result.get("success"))) {
                throw new BizException(400, "退款未成功");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(503, "退款服务暂不可用");
        }
    }
}
