package com.snow.trade.order.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.order.dto.Dtos;
import com.snow.trade.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * UC-11 创建订单 / UC-12 支付 / UC-13 撤销 / UC-15 确认收货 / UC-18 发货。
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("status", "UP", "service", "order-service", "port", 8083));
    }

    @PostMapping
    public ApiResult<Dtos.OrderView> create(@Valid @RequestBody Dtos.CreateReq req) {
        return ApiResult.ok(orderService.create(req));
    }

    @PostMapping("/{id}/pay")
    public ApiResult<Dtos.OrderView> pay(@PathVariable Long id) {
        return ApiResult.ok(orderService.pay(id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResult<Dtos.OrderView> cancel(@PathVariable Long id) {
        return ApiResult.ok(orderService.cancel(id));
    }

    @PostMapping("/{id}/ship")
    public ApiResult<Dtos.OrderView> ship(@PathVariable Long id, @Valid @RequestBody Dtos.ShipReq req) {
        return ApiResult.ok(orderService.ship(id, req));
    }

    @PostMapping("/{id}/confirm")
    public ApiResult<Dtos.OrderView> confirm(@PathVariable Long id) {
        return ApiResult.ok(orderService.confirm(id));
    }

    @GetMapping("/{id}")
    public ApiResult<Dtos.OrderView> detail(@PathVariable Long id) {
        return ApiResult.ok(orderService.detail(id));
    }

    @GetMapping("/buyer")
    public ApiResult<List<Dtos.OrderView>> purchases(@RequestParam(required = false) Integer status) {
        return ApiResult.ok(orderService.myPurchases(status));
    }

    @GetMapping("/seller")
    public ApiResult<List<Dtos.OrderView>> sales(@RequestParam(required = false) Integer status) {
        return ApiResult.ok(orderService.mySales(status));
    }

    /** 上架商品时可选的溯源订单。 */
    @GetMapping("/traceable")
    public ApiResult<List<Map<String, Object>>> traceable() {
        return ApiResult.ok(orderService.traceableOrders(com.snow.trade.common.UserContext.requireUserId()));
    }
}
