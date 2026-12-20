package com.snow.trade.order.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.JwtUtil;
import com.snow.trade.order.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 仅供其它服务调用（回环地址），网关不对外暴露。
 */
@RestController
@RequestMapping("/api/order/internal")
public class InternalOrderController {

    private final OrderService orderService;

    private final JwtUtil jwt;

    public InternalOrderController(OrderService orderService, JwtUtil jwt) {
        this.jwt = jwt;
        this.orderService = orderService;
    }

    @GetMapping("/trace-check")
    public ApiResult<Map<String, Object>> traceCheck(@RequestParam Long orderId, @RequestParam Long userId) {
        return ApiResult.ok(orderService.traceCheck(orderId, userId));
    }

    @GetMapping("/traceable")
    public ApiResult<List<Map<String, Object>>> traceable(@RequestParam Long userId) {
        return ApiResult.ok(orderService.traceableOrders(userId));
    }

    @GetMapping("/reviewable")
    public ApiResult<Boolean> reviewable(@RequestParam Long orderId, @RequestParam Long userId) {
        return ApiResult.ok(orderService.reviewable(orderId, userId));
    }

    /** 订单简要信息（售后、溯源等内部服务使用）。 */
    @GetMapping("/{id}/brief")
    public ApiResult<Map<String, Object>> brief(@PathVariable Long id) {
        return ApiResult.ok(orderService.brief(id));
    }

    /** 物流状态回写。 */
    @PostMapping("/{id}/logistics")
    public ApiResult<Void> logistics(@PathVariable Long id,
                                     @RequestParam Integer status,
                                     @RequestParam(required = false) String location) {
        orderService.updateLogistics(id, status, location);
        return ApiResult.ok();
    }

    /** 售后状态回写：start/restored/refunded/returning。 */
    @PostMapping("/{id}/aftersale")
    public ApiResult<Void> aftersale(@PathVariable Long id, @RequestParam String action,
            @RequestHeader(value = "X-Aftersale-Token", required = false) String token) {
        jwt.requireAftersale(token, id, action);
        orderService.updateAftersale(id, action);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/transit")
    public ApiResult<Void> transit(@PathVariable Long id, @RequestParam int to,
                                   @RequestParam(required = false) String note,
                                   @RequestHeader(value = "X-Aftersale-Token", required = false) String token) {
        jwt.requireAftersale(token, id, "transit-" + to);
        orderService.transit(id, to, note);
        return ApiResult.ok();
    }
}
