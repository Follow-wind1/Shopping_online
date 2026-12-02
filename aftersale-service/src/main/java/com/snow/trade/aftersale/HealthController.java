package com.snow.trade.aftersale;

import com.snow.trade.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 服务自检接口，供启停脚本与网关调用。
 */
@RestController
@RequestMapping("/api/aftersale")
public class HealthController {

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of(
                "service", "aftersale-service",
                "status", "UP",
                "port", 8086
        ));
    }
}
