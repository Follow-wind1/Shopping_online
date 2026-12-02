package com.snow.trade.product.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.product.dto.Dtos;
import com.snow.trade.product.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 平台管理员：审核商品上架申请、强制下架违规商品。
 */
@RestController
@RequestMapping("/api/admin/product")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/pending")
    public ApiResult<List<Dtos.ProductView>> pending() {
        UserContext.requireAdmin();
        return ApiResult.ok(productService.pending());
    }

    @PostMapping("/{id}/audit")
    public ApiResult<Dtos.ProductView> audit(@PathVariable Long id, @RequestBody Dtos.AuditReq req) {
        UserContext.requireAdmin();
        return ApiResult.ok(productService.audit(id, req));
    }

    @PostMapping("/{id}/offshelf")
    public ApiResult<Dtos.ProductView> offShelf(@PathVariable Long id,
                                                @RequestParam(required = false) String reason) {
        UserContext.requireAdmin();
        return ApiResult.ok(productService.forceOffShelf(id, reason == null ? "违规商品，平台强制下架" : reason));
    }
}
