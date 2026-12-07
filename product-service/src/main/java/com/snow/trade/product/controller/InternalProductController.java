package com.snow.trade.product.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.product.dto.Dtos;
import com.snow.trade.product.service.ProductService;
import org.springframework.web.bind.annotation.*;

/**
 * 仅供订单服务调用（部署在同一主机回环地址，网关不对外暴露）。
 */
@RestController
@RequestMapping("/api/product/internal")
public class InternalProductController {

    private final ProductService productService;

    public InternalProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{id}")
    public ApiResult<Dtos.InternalProduct> get(@PathVariable Long id) {
        return ApiResult.ok(productService.internal(id));
    }

    @PostMapping("/{id}/lock")
    public ApiResult<Void> lock(@PathVariable Long id, @RequestParam(defaultValue = "1") int qty) {
        productService.lock(id, qty);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/sold")
    public ApiResult<Void> sold(@PathVariable Long id, @RequestParam(defaultValue = "1") int qty) {
        productService.addSold(id, qty);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/release")
    public ApiResult<Void> release(@PathVariable Long id, @RequestParam(defaultValue = "1") int qty) {
        productService.release(id, qty);
        return ApiResult.ok();
    }
}
