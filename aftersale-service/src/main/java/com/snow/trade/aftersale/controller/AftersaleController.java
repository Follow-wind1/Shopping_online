package com.snow.trade.aftersale.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.BizException;
import com.snow.trade.common.UserContext;
import com.snow.trade.aftersale.service.AftersaleService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/aftersale")
public class AftersaleController {

    public record ApplyReq(@NotNull Long orderId, Integer type, @NotBlank String reason, String evidenceUrl) { }

    public record JudgeReq(@NotBlank String decision, String remark) { }

    private final AftersaleService service;

    public AftersaleController(AftersaleService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("service", "aftersale-service", "status", "UP", "port", 8086));
    }

    @PostMapping
    public ApiResult<Map<String, Object>> apply(@RequestBody @jakarta.validation.Valid ApplyReq req) {
        return ApiResult.ok(service.apply(UserContext.userId(), req.orderId(),
                req.type() == null ? 0 : req.type(), req.reason(), req.evidenceUrl()));
    }

    @GetMapping("/mine")
    public ApiResult<List<Map<String, Object>>> mine() {
        return ApiResult.ok(service.mine(UserContext.userId()));
    }

    /** 客服工作台：待处理（status=0）或全部。 */
    @GetMapping("/list")
    public ApiResult<List<Map<String, Object>>> list(@RequestParam(required = false) Integer status) {
        requireStaff();
        return ApiResult.ok(service.list(status));
    }

    @PostMapping("/{id}/judge")
    public ApiResult<Map<String, Object>> judge(@PathVariable Long id, @RequestBody @jakarta.validation.Valid JudgeReq req) {
        requireStaff();
        return ApiResult.ok(service.judge(id, req.decision(), req.remark()));
    }

    @PostMapping("/{id}/confirm-return")
    public ApiResult<Map<String, Object>> confirmReturn(@PathVariable Long id) {
        requireStaff();
        return ApiResult.ok(service.confirmReturn(id));
    }

    private void requireStaff() {
        int role = UserContext.role();
        if (role != 2 && role != 3) {
            throw new BizException(403, "只有客服或管理员可以处理售后");
        }
    }
}
