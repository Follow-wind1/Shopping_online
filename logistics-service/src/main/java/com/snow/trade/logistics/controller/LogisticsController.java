package com.snow.trade.logistics.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.logistics.service.LogisticsService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/logistics")
public class LogisticsController {

    private final LogisticsService logistics;

    public LogisticsController(LogisticsService logistics) {
        this.logistics = logistics;
    }

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("service", "logistics-service", "status", "UP", "port", 8085));
    }

    /** 订单服务内部调用：发货建单。 */
    @PostMapping("/internal/collect")
    public ApiResult<Map<String, Object>> collect(@RequestBody Map<String, Object> body) {
        Long orderId = Long.valueOf(String.valueOf(body.get("orderId")));
        String trackingNo = String.valueOf(body.get("trackingNo"));
        String company = String.valueOf(body.get("company"));
        String origin = body.get("origin") == null ? null : String.valueOf(body.get("origin"));
        return ApiResult.ok(logistics.collect(orderId, trackingNo, company, origin));
    }

    /** 模拟物流公司推送。 */
    @PostMapping("/push")
    public ApiResult<Map<String, Object>> push(@RequestBody Map<String, Object> body) {
        String trackingNo = String.valueOf(body.get("trackingNo"));
        String location = body.get("location") == null ? null : String.valueOf(body.get("location"));
        Integer status = body.get("status") == null ? null : Integer.valueOf(String.valueOf(body.get("status")));
        return ApiResult.ok(logistics.push(trackingNo, location, status));
    }

    /** 演示用：把该订单的物流推进一个节点。 */
    @PostMapping("/{orderId}/next")
    public ApiResult<Map<String, Object>> next(@PathVariable Long orderId) {
        return ApiResult.ok(logistics.next(orderId));
    }

    @GetMapping("/{orderId}")
    public ApiResult<Map<String, Object>> detail(@PathVariable Long orderId) {
        return ApiResult.ok(logistics.detail(orderId));
    }
}
