package com.snow.trade.chat.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.chat.service.ChatService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    public record OpenReq(@NotNull Long otherUserId, Long productId, Long orderId) { }

    public record SendReq(@NotBlank String content) { }

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public ApiResult<Map<String, Object>> health() {
        return ApiResult.ok(Map.of("service", "chat-service", "status", "UP", "port", 8087));
    }

    @PostMapping("/sessions")
    public ApiResult<Map<String, Object>> open(@RequestBody @jakarta.validation.Valid OpenReq req) {
        return ApiResult.ok(service.open(UserContext.userId(), req.otherUserId(), req.productId(), req.orderId()));
    }

    @GetMapping("/sessions")
    public ApiResult<List<Map<String, Object>>> list() {
        return ApiResult.ok(service.list(UserContext.userId()));
    }

    @GetMapping("/sessions/{id}/messages")
    public ApiResult<List<Map<String, Object>>> messages(@PathVariable Long id) {
        return ApiResult.ok(service.messages(UserContext.userId(), id));
    }

    @PostMapping("/sessions/{id}/messages")
    public ApiResult<Map<String, Object>> send(@PathVariable Long id,
                                               @RequestBody @jakarta.validation.Valid SendReq req) {
        return ApiResult.ok(service.send(UserContext.userId(), id, req.content()));
    }
}
