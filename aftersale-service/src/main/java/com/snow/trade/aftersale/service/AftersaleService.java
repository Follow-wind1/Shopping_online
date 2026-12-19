package com.snow.trade.aftersale.service;

import com.snow.trade.common.BizException;
import com.snow.trade.aftersale.entity.RefundRequest;
import com.snow.trade.aftersale.repo.RefundRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AftersaleService {

    private static final String[] STATUS_NAMES = {"待处理", "已退款", "退货退款中", "已驳回", "已关闭"};
    private static final String[] TYPE_NAMES = {"退款", "投诉"};

    private final RefundRequestRepository repo;
    private final WebClient orderClient;
    private final WebClient payClient;

    public AftersaleService(RefundRequestRepository repo,
                            @Value("${trade.order-service-url}") String orderUrl,
                            @Value("${trade.payment-service-url}") String payUrl) {
        this.repo = repo;
        this.orderClient = WebClient.builder().baseUrl(orderUrl).build();
        this.payClient = WebClient.builder().baseUrl(payUrl).build();
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> apply(Long userId, Long orderId, Integer type, String reason, String evidenceUrl) {
        Map<String, Object> info = orderInfo(orderId);
        Long buyerId = toLong(info.get("buyerId"));
        if (!userId.equals(buyerId)) {
            throw new BizException(403, "只能对自己的订单申请售后");
        }
        int status = Integer.parseInt(String.valueOf(info.get("status")));
        if (status == 0) {
            throw new BizException(400, "订单还未付款，不能申请售后");
        }
        if (status == 4 || status == 6) {
            throw new BizException(400, "订单已撤销或已退款，不能申请售后");
        }
        if (repo.existsByOrderIdAndStatusIn(orderId, List.of(0, 2))) {
            throw new BizException(400, "该订单已有处理中的售后申请");
        }

        RefundRequest r = new RefundRequest();
        r.setOrderId(orderId);
        r.setApplicantId(userId);
        r.setSellerId(toLong(info.get("sellerId")));
        r.setType(type == null ? 0 : type);
        r.setReason(reason);
        r.setEvidenceUrl(evidenceUrl);
        Object amount = info.get("totalAmount");
        r.setAmount(amount == null ? null : new BigDecimal(String.valueOf(amount)));
        r.setStatus(0);
        repo.save(r);
        markOrder(orderId, "start");
        return view(r);
    }

    public List<Map<String, Object>> mine(Long userId) {
        return repo.findByApplicantIdOrderByIdDesc(userId).stream().map(this::view).toList();
    }

    public List<Map<String, Object>> list(Integer status) {
        List<RefundRequest> list = status == null
                ? repo.findAllByOrderByIdDesc()
                : repo.findByStatusOrderByIdAsc(status);
        return list.stream().map(this::view).toList();
    }

    /** 客服判定：refund 仅退款 / return 退货退款 / reject 驳回。 */
    @Transactional
    public Map<String, Object> judge(Long id, String decision, String remark) {
        RefundRequest r = repo.findById(id).orElseThrow(() -> new BizException(404, "售后申请不存在"));
        if (r.getStatus() != 0) {
            throw new BizException(400, "该申请已处理，不能重复判定");
        }
        r.setRemark(remark);
        r.setProcessedAt(LocalDateTime.now());
        switch (decision == null ? "" : decision) {
            case "refund" -> {
                refund(r);
                r.setStatus(1);
                markOrder(r.getOrderId(), "refunded");
            }
            case "return" -> {
                r.setStatus(2);
                markOrder(r.getOrderId(), "returning");
            }
            case "reject" -> {
                r.setStatus(3);
                markOrder(r.getOrderId(), "restored");
            }
            default -> throw new BizException(400, "判定结果只能是 refund / return / reject");
        }
        repo.save(r);
        return view(r);
    }

    /** 卖家确认收到退货后执行退款。 */
    @Transactional
    public Map<String, Object> confirmReturn(Long id) {
        RefundRequest r = repo.findById(id).orElseThrow(() -> new BizException(404, "售后申请不存在"));
        if (r.getStatus() != 2) {
            throw new BizException(400, "只有退货退款中的申请可以确认收货");
        }
        refund(r);
        r.setStatus(1);
        r.setProcessedAt(LocalDateTime.now());
        repo.save(r);
        markOrder(r.getOrderId(), "refunded");
        return view(r);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> orderInfo(Long orderId) {
        try {
            Map<String, Object> resp = orderClient.get()
                    .uri("/api/order/internal/" + orderId + "/brief")
                    .retrieve().bodyToMono(Map.class).block();
            if (resp == null || resp.get("data") == null) {
                throw new BizException(503, "订单服务返回为空");
            }
            return (Map<String, Object>) resp.get("data");
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(503, "订单服务暂不可用");
        }
    }

    private void markOrder(Long orderId, String action) {
        try {
            Map response = orderClient.post()
                    .uri(uri -> uri.path("/api/order/internal/" + orderId + "/aftersale")
                            .queryParam("action", action).build())
                    .retrieve().bodyToMono(Map.class).block();
            requireSuccess(response, "订单状态更新");
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(503, "订单服务暂不可用，售后状态未更新");
        }
    }

    private void refund(RefundRequest r) {
        try {
            Map<String, Object> body = new java.util.LinkedHashMap<>();
            body.put("orderId", r.getOrderId());
            body.put("amount", r.getAmount() == null ? BigDecimal.ZERO : r.getAmount());
            Map response = payClient.post().uri("/api/pay/platform/refund")
                    .bodyValue(body)
                    .retrieve().bodyToMono(Map.class).block();
            Map data = requireSuccess(response, "退款");
            if (!Boolean.TRUE.equals(data.get("success"))) {
                throw new BizException(400, "退款服务未确认退款成功");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(503, "退款服务暂不可用，售后申请未标记为已退款");
        }
    }

    private Map requireSuccess(Map response, String operation) {
        if (response == null) {
            throw new BizException(503, operation + "服务返回为空");
        }
        Object code = response.get("code");
        if (code instanceof Number number && number.intValue() != 0) {
            throw new BizException(number.intValue(), String.valueOf(response.getOrDefault("message", operation + "失败")));
        }
        Object data = response.get("data");
        if (data == null) {
            return Map.of();
        }
        if (!(data instanceof Map map)) {
            throw new BizException(503, operation + "服务响应格式错误");
        }
        return map;
    }

    private Long toLong(Object o) {
        return o == null ? null : Long.valueOf(String.valueOf(o));
    }

    private Map<String, Object> view(RefundRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("orderId", r.getOrderId());
        m.put("applicantId", r.getApplicantId());
        m.put("sellerId", r.getSellerId());
        m.put("type", r.getType());
        m.put("typeName", TYPE_NAMES[Math.min(1, r.getType())]);
        m.put("reason", r.getReason());
        m.put("amount", r.getAmount());
        m.put("status", r.getStatus());
        m.put("statusName", STATUS_NAMES[r.getStatus()]);
        m.put("remark", r.getRemark());
        m.put("createdAt", r.getCreatedAt());
        m.put("processedAt", r.getProcessedAt());
        return m;
    }
}
