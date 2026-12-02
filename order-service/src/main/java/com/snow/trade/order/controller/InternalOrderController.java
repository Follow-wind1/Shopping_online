package com.snow.trade.order.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.order.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 仅供其它服务调用（回环地址），网关不对外暴露。
 */
@RestController
@RequestMapping("/api/order/internal")
public class InternalOrderController {

    private final OrderService orderService;

    public InternalOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/trace-check")
    public ApiResult<Map<String, Object>> traceCheck(@RequestParam Long orderId, @RequestParam Long userId) {
        return ApiResult.ok(orderService.traceCheck(orderId, userId));
    }

    @GetMapping("/reviewable")
    public ApiResult<Boolean> reviewable(@RequestParam Long orderId, @RequestParam Long userId) {
        return ApiResult.ok(orderService.reviewable(orderId, userId));
    }

    @PostMapping("/{id}/transit")
    public ApiResult<Void> transit(@PathVariable Long id, @RequestParam int to,
                                   @RequestParam(required = false) String note) {
        orderService.transit(id, to, note);
        return ApiResult.ok();
    }
}
