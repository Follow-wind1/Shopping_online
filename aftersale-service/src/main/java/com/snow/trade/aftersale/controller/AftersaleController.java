package com.snow.trade.aftersale.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.aftersale.entity.RefundImage;
import com.snow.trade.aftersale.service.AftersaleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/aftersale")
public class AftersaleController {

    public record JudgeReq(@NotBlank String decision, @Size(max = 300) String remark) { }
    public record ReturnReq(@NotBlank @Size(max = 64) String trackingNo) { }

    private final AftersaleService service;

    public AftersaleController(AftersaleService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("service", "aftersale-service", "status", "UP", "port", 8086));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<Map<String, Object>> apply(@RequestParam(required = false) Long orderId,
            @RequestParam(defaultValue = "0") Integer type, @RequestParam(defaultValue = "") String reason,
            @RequestParam(required = false) List<MultipartFile> images) {
        return ApiResult.ok(service.apply(UserContext.requireUserId(), orderId, type, reason, images));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResult<Void> missingImages() {
        return ApiResult.fail(400, "申请售后需要上传图片，请更新客户端后重新申请");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ApiResult<Void> tooLarge() {
        return ApiResult.fail(400, "最多 4 张图片，单张不能超过 3 MB");
    }

    @GetMapping("/mine")
    public ApiResult<List<Map<String, Object>>> mine() {
        return ApiResult.ok(service.mine(UserContext.requireUserId()));
    }

    @GetMapping("/seller")
    public ApiResult<List<Map<String, Object>>> seller() {
        return ApiResult.ok(service.sold(UserContext.requireUserId()));
    }

    @GetMapping("/{id}")
    public ApiResult<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResult.ok(service.detail(id));
    }

    @GetMapping("/{id}/images/{position}")
    public ResponseEntity<byte[]> image(@PathVariable Long id, @PathVariable int position) {
        RefundImage image = service.image(id, position);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(image.getContentType())).body(image.getContent());
    }

    @GetMapping("/list")
    public ApiResult<List<Map<String, Object>>> list(@RequestParam(required = false) Integer status) {
        UserContext.requireStaff();
        return ApiResult.ok(service.list(status));
    }

    @GetMapping("/{id}/chat-scope")
    public ApiResult<Map<String, Long>> chatScope(@PathVariable Long id) {
        UserContext.requireStaff();
        return ApiResult.ok(service.chatScope(id));
    }

    @PostMapping("/{id}/judge")
    public ApiResult<Map<String, Object>> judge(@PathVariable Long id, @RequestBody @Valid JudgeReq req) {
        UserContext.requireStaff();
        return ApiResult.ok(service.judge(id, req.decision(), req.remark()));
    }

    @PostMapping("/{id}/return-shipment")
    public ApiResult<Map<String, Object>> shipReturn(@PathVariable Long id, @RequestBody @Valid ReturnReq req) {
        return ApiResult.ok(service.shipReturn(id, UserContext.requireUserId(), req.trackingNo()));
    }

    @PostMapping("/{id}/confirm-return")
    public ApiResult<Map<String, Object>> confirmReturn(@PathVariable Long id) {
        return ApiResult.ok(service.confirmReturn(id, UserContext.requireUserId()));
    }
}
