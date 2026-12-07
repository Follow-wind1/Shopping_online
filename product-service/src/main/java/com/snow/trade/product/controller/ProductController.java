package com.snow.trade.product.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.product.dto.Dtos;
import com.snow.trade.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * UC-03 搜索 / UC-04 详情与评价 / UC-08 上架 / UC-09 下架 / 素材上传。
 */
@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    @Value("${trade.upload-dir:uploads}")
    private String uploadDir;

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
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer itemCondition,
            @RequestParam(required = false) Boolean traceable,
            @RequestParam(required = false) String condition,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResult.ok(productService.search(keyword, category, tag, type, itemCondition, traceable, condition,
                minPrice, maxPrice, sort, page, size));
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

    @GetMapping("/tags")
    public ApiResult<List<String>> tags() {
        return ApiResult.ok(productService.tags());
    }

    @GetMapping("/mine")
    public ApiResult<List<Dtos.ProductView>> mine() {
        return ApiResult.ok(productService.mine());
    }

    @GetMapping("/by-ids")
    public ApiResult<List<Dtos.ProductView>> byIds(@RequestParam List<Long> ids) {
        return ApiResult.ok(productService.byIds(ids));
    }

    @GetMapping("/traceable-orders")
    public ApiResult<List<Dtos.TraceOrder>> traceableOrders() {
        return ApiResult.ok(productService.traceableOrders());
    }

    @GetMapping("/reviewed-orders")
    public ApiResult<List<Long>> reviewedOrders(@RequestParam List<Long> ids) {
        return ApiResult.ok(productService.reviewedOrders(ids));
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

    /** 商品图片 / 视频上传：返回可直接访问的相对地址。 */
    @PostMapping("/upload")
    public ApiResult<Dtos.UploadResp> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return ApiResult.fail(400, "文件为空");
        }
        String origin = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.')).toLowerCase(Locale.ROOT) : "";
        boolean image = ext.matches("\\.(jpg|jpeg|png|webp|gif|bmp)");
        boolean video = ext.matches("\\.(mp4|webm|mov|m4v)");
        if (!image && !video) {
            return ApiResult.fail(400, "只支持图片（jpg/png/webp）或视频（mp4/webm/mov）");
        }
        if (file.getSize() > 30L * 1024 * 1024) {
            return ApiResult.fail(400, "单个文件不能超过 30MB");
        }
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        Files.copy(file.getInputStream(), dir.resolve(name));
        return ApiResult.ok(new Dtos.UploadResp("/uploads/" + name));
    }
}
