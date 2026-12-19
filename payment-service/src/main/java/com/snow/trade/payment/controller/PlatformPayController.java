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

    private final Map<Long, PaymentRecord> records = new ConcurrentHashMap<>();

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("status", "UP", "service", "payment-service", "port", 8084));
    }

    @PostMapping("/pay")
    public synchronized ApiResult<Map<String, Object>> pay(@RequestBody Map<String, Object> body) {
        try {
            Long orderId = Long.valueOf(String.valueOf(body.get("orderId")));
            BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
            if (orderId <= 0 || amount.signum() <= 0) {
                return ApiResult.fail(400, "订单号与支付金额必须为正数");
            }
            PaymentRecord existing = records.get(orderId);
            if (existing != null) {
                if (existing.amount().compareTo(amount) != 0 || "REFUNDED".equals(existing.status())) {
                    return ApiResult.fail(400, "该订单已有不同金额或已退款的支付记录");
                }
                return ApiResult.ok(Map.of("success", true, "transactionId", existing.transactionId()));
            }
            String tx = "TX" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
            PaymentRecord record = new PaymentRecord(orderId, amount, tx, "SUCCESS", LocalDateTime.now().toString());
            records.put(orderId, record);
            return ApiResult.ok(Map.of("success", true, "transactionId", tx));
        } catch (RuntimeException e) {
            return ApiResult.fail(400, "支付请求格式无效");
        }
    }

    @PostMapping("/refund")
    public synchronized ApiResult<Map<String, Object>> refund(@RequestBody Map<String, Object> body) {
        try {
            Long orderId = Long.valueOf(String.valueOf(body.get("orderId")));
            BigDecimal amount = new BigDecimal(String.valueOf(body.get("amount")));
            PaymentRecord record = records.get(orderId);
            if (record == null) {
                return ApiResult.fail(400, "找不到该订单的支付记录");
            }
            if (amount.signum() <= 0 || record.amount().compareTo(amount) != 0) {
                return ApiResult.fail(400, "退款金额与原支付金额不一致");
            }
            if (!"REFUNDED".equals(record.status())) {
                records.put(orderId, new PaymentRecord(record.orderId(), record.amount(), record.transactionId(),
                        "REFUNDED", record.paidAt()));
            }
            return ApiResult.ok(Map.of("success", true, "orderId", orderId));
        } catch (RuntimeException e) {
            return ApiResult.fail(400, "退款请求格式无效");
        }
    }

    @GetMapping("/records/{orderId}")
    public ApiResult<Map<String, Object>> record(@PathVariable Long orderId) {
        PaymentRecord record = records.get(orderId);
        if (record == null) {
            return ApiResult.ok(Map.of("orderId", orderId, "status", "NONE"));
        }
        return ApiResult.ok(Map.of("orderId", record.orderId(), "amount", record.amount(),
                "transactionId", record.transactionId(), "status", record.status(), "paidAt", record.paidAt()));
    }

    private record PaymentRecord(Long orderId, BigDecimal amount, String transactionId, String status, String paidAt) { }
}
