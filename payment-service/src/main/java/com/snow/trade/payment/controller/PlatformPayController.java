package com.snow.trade.payment.controller;

import com.snow.trade.common.ApiResult;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模拟外部支付平台（对应需求中的"支付系统"参与者）。
 * 只负责收单与退款，不保存订单状态；支付结果由订单服务决定。
 */
@RestController
@RequestMapping("/api/pay/platform")
public class PlatformPayController {

    private final Map<Long, Map<String, Object>> records = new ConcurrentHashMap<>();

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("status", "UP", "service", "payment-service", "port", 8084));
    }

    @PostMapping("/pay")
    public ApiResult<Map<String, Object>> pay(@RequestBody Map<String, Object> body) {
        Long orderId = Long.valueOf(String.valueOf(body.get("orderId")));
        BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
        String tx = "TX" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        records.put(orderId, Map.of("orderId", orderId, "amount", amount, "transactionId", tx,
                "status", "SUCCESS", "paidAt", LocalDateTime.now().toString()));
        return ApiResult.ok(Map.of("success", true, "transactionId", tx));
    }

    @PostMapping("/refund")
    public ApiResult<Map<String, Object>> refund(@RequestBody Map<String, Object> body) {
        Long orderId = Long.valueOf(String.valueOf(body.get("orderId")));
        records.computeIfPresent(orderId, (k, v) -> Map.of("orderId", orderId, "amount", v.get("amount"),
                "transactionId", v.get("transactionId"), "status", "REFUNDED",
                "paidAt", String.valueOf(v.get("paidAt"))));
        return ApiResult.ok(Map.of("success", true, "orderId", orderId));
    }

    @GetMapping("/records/{orderId}")
    public ApiResult<Map<String, Object>> record(@PathVariable Long orderId) {
        return ApiResult.ok(records.getOrDefault(orderId, Map.of("orderId", orderId, "status", "NONE")));
    }
}
