package com.snow.trade.aftersale.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.JwtUtil;
import com.snow.trade.common.UserContext;
import com.snow.trade.aftersale.entity.RefundImage;
import com.snow.trade.aftersale.repo.RefundImageRepository;
import org.springframework.web.multipart.MultipartFile;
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
    private final RefundImageRepository images;
    private final JwtUtil jwt;
    private final WebClient orderClient;
    private final WebClient payClient;

    public AftersaleService(RefundRequestRepository repo, RefundImageRepository images, JwtUtil jwt,
                            @Value("${trade.order-service-url}") String orderUrl,
                            @Value("${trade.payment-service-url}") String payUrl) {
        this.repo = repo;
        this.images = images;
        this.jwt = jwt;
        this.orderClient = WebClient.builder().baseUrl(orderUrl).build();
        this.payClient = WebClient.builder().baseUrl(payUrl).build();
    }

    @Transactional
    public Map<String, Object> apply(Long userId, Long orderId, Integer type, String reason,
                                     List<MultipartFile> files) {
        if (orderId == null || orderId <= 0 || type == null || (type != 0 && type != 1)) {
            throw new BizException(400, "订单或申请类型无效");
        }
        if (reason == null || reason.isBlank() || reason.length() > 300) {
            throw new BizException(400, "请填写 1 至 300 字的售后原因");
        }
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
        if (status == 5 || repo.existsByOrderIdAndStatusIn(orderId, List.of(0, 2))) {
            throw new BizException(400, "该订单已有处理中的售后申请");
        }

        List<Evidence> evidence = Evidence.validate(files);
        RefundRequest r = new RefundRequest();
        r.setOrderId(orderId);
        r.setApplicantId(userId);
        r.setSellerId(toLong(info.get("sellerId")));
        r.setType(type);
        r.setReason(reason.strip());
        r.setImageCount(evidence.size());
        Object amount = info.get("totalAmount");
        r.setAmount(amount == null ? null : new BigDecimal(String.valueOf(amount)));
        r.setStatus(0);
        repo.save(r);
        for (int i = 0; i < evidence.size(); i++) {
            Evidence image = evidence.get(i);
            images.save(new RefundImage(r.getId(), i, image.type(), image.bytes()));
        }
        images.flush();
        markOrder(orderId, "start");
        return view(r);
    }

    public List<Map<String, Object>> mine(Long userId) {
        return repo.findByApplicantIdOrderByIdDesc(userId).stream().map(this::view).toList();
    }

    public List<Map<String, Object>> sold(Long sellerId) {
        return repo.findBySellerIdOrderByIdDesc(sellerId).stream().map(this::view).toList();
    }

    private RefundRequest accessible(Long id) {
        Long uid = UserContext.requireUserId();
        RefundRequest r = repo.findById(id).orElseThrow(() -> new BizException(404, "售后申请不存在"));
        if (!uid.equals(r.getApplicantId()) && !uid.equals(r.getSellerId())) {
            UserContext.requireStaff();
        }
        return r;
    }

    public Map<String, Object> detail(Long id) {
        return view(accessible(id));
    }

    public RefundImage image(Long id, int position) {
        accessible(id);
        return images.findByRequestIdAndPosition(id, position)
                .orElseThrow(() -> new BizException(404, "凭证不存在"));
    }

    /** 聊天服务按工单取证，交易双方及商品均由服务端核对。 */
    public Map<String, Long> chatScope(Long id) {
        RefundRequest r = accessible(id);
        Map<String, Object> order = orderInfo(r.getOrderId());
        Long product = toLong(order.get("productId"));
        if (product == null || !r.getApplicantId().equals(toLong(order.get("buyerId")))
                || r.getSellerId() == null || !r.getSellerId().equals(toLong(order.get("sellerId")))) {
            throw new BizException(400, "无法核对工单对应的交易信息");
        }
        return Map.of("buyerId", r.getApplicantId(), "sellerId", r.getSellerId(),
                "orderId", r.getOrderId(), "productId", product);
    }

    private RefundRequest locked(Long id) {
        return repo.findForUpdateById(id).orElseThrow(() -> new BizException(404, "售后申请不存在"));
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
        RefundRequest r = locked(id);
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

    @Transactional
    public Map<String, Object> shipReturn(Long id, Long buyerId, String trackingNo) {
        RefundRequest r = locked(id);
        if (!buyerId.equals(r.getApplicantId())) {
            throw new BizException(403, "只有申请售后的买家可以提交退货单号");
        }
        if (r.getStatus() != 2 || r.getReturnTrackingNo() != null) {
            throw new BizException(400, "当前工单无需寄回或已提交单号");
        }
        String no = trackingNo == null ? "" : trackingNo.strip();
        if (!no.matches("[A-Za-z0-9][A-Za-z0-9-]{0,63}")) {
            throw new BizException(400, "请填写有效的快递单号，限字母、数字及连字符");
        }
        r.setReturnTrackingNo(no);
        r.setReturnedAt(LocalDateTime.now());
        return view(r);
    }

    /** 卖家确认收到退货后执行退款。 */
    @Transactional
    public Map<String, Object> confirmReturn(Long id, Long sellerId) {
        RefundRequest r = locked(id);
        if (!sellerId.equals(r.getSellerId())) {
            throw new BizException(403, "只有该订单的卖家可以确认收到退货");
        }
        if (r.getStatus() != 2 || r.getReturnTrackingNo() == null) {
            throw new BizException(400, "仅在买家已提交退货快递单号后才能确认收货");
        }
        r.setReceivedAt(LocalDateTime.now());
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
                    .retrieve().bodyToMono(Map.class).block(java.time.Duration.ofSeconds(8));
            return requireSuccess(resp, "查询订单");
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
                    .header("X-Aftersale-Token", jwt.aftersaleToken(orderId, action))
                    .retrieve().bodyToMono(Map.class).block(java.time.Duration.ofSeconds(8));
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
                    .retrieve().bodyToMono(Map.class).block(java.time.Duration.ofSeconds(8));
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
        m.put("statusName", r.getStatus() == 2
                ? (r.getReturnTrackingNo() == null ? "待买家寄回" : "待商家签收")
                : STATUS_NAMES[r.getStatus()]);
        m.put("imageCount", r.getImageCount());
        m.put("returnTrackingNo", r.getReturnTrackingNo());
        m.put("returnedAt", r.getReturnedAt());
        m.put("receivedAt", r.getReceivedAt());
        m.put("remark", r.getRemark());
        m.put("createdAt", r.getCreatedAt());
        m.put("processedAt", r.getProcessedAt());
        return m;
    }
}
