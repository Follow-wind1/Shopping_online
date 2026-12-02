package com.snow.trade.product.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.product.dto.Dtos;
import com.snow.trade.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * UC-03 搜索 / UC-04 详情与评价 / UC-08 上架 / UC-09 下架。
 */
@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("status", "UP", "service", "product-service", "port", 8082));
    }

    @GetMapping("/list")
    public ApiResult<Dtos.PageResp<Dtos.ProductView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Boolean traceable,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResult.ok(productService.search(keyword, category, type, traceable, minPrice, maxPrice, sort, page, size));
    }

    @GetMapping("/detail/{id}")
    public ApiResult<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResult.ok(productService.detail(id));
    }

    @GetMapping("/reviews/{productId}")
    public ApiResult<List<Dtos.ReviewView>> reviews(@PathVariable Long productId) {
        return ApiResult.ok(productService.reviews(productId));
    }

    @GetMapping("/categories")
    public ApiResult<List<String>> categories() {
        return ApiResult.ok(productService.categories());
    }

    @GetMapping("/mine")
    public ApiResult<List<Dtos.ProductView>> mine() {
        return ApiResult.ok(productService.mine());
    }

    @PostMapping
    public ApiResult<Dtos.ProductView> create(@Valid @RequestBody Dtos.CreateReq req) {
        return ApiResult.ok(productService.create(req));
    }

    @PutMapping("/{id}")
    public ApiResult<Dtos.ProductView> update(@PathVariable Long id, @Valid @RequestBody Dtos.UpdateReq req) {
        return ApiResult.ok(productService.update(id, req));
    }

    @PostMapping("/{id}/offshelf")
    public ApiResult<Dtos.ProductView> offShelf(@PathVariable Long id) {
        return ApiResult.ok(productService.offShelf(id));
    }

    @PostMapping("/reviews")
    public ApiResult<Dtos.ReviewView> review(@Valid @RequestBody Dtos.ReviewCreateReq req) {
        return ApiResult.ok(productService.review(req));
    }
}
