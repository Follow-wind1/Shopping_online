package com.snow.trade.order.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.UserContext;
import com.snow.trade.order.client.PaymentClient;
import com.snow.trade.order.client.ProductClient;
import com.snow.trade.order.dto.Dtos;
import com.snow.trade.order.entity.LogisticsRecord;
import com.snow.trade.order.entity.Order;
import com.snow.trade.order.entity.OrderItem;
import com.snow.trade.order.entity.Payment;
import com.snow.trade.order.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单生命周期：创建（锁库存）→ 支付 → 发货 → 确认收货 → 评价，以及撤销与售后状态流转。
 */
@Service
public class OrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final PaymentRepository payments;
    private final LogisticsRepository logistics;
    private final ProductClient productClient;
    private final PaymentClient paymentClient;

    @org.springframework.beans.factory.annotation.Value("${trade.logistics-service-url:http://127.0.0.1:8085}")
    private String logisticsUrl;

    public OrderService(OrderRepository orders, OrderItemRepository items, PaymentRepository payments,
                        LogisticsRepository logistics, ProductClient productClient, PaymentClient paymentClient) {
        this.orders = orders;
        this.items = items;
        this.payments = payments;
        this.logistics = logistics;
        this.productClient = productClient;
        this.paymentClient = paymentClient;
    }

    /** UC-11 创建订单：校验商品 → 锁库存 → 写订单与明细（同一本地事务）。 */
    @Transactional
    public Dtos.OrderView create(Dtos.CreateReq req) {
        Long buyer = UserContext.requireUserId();
        int qty = req.quantity() == null ? 1 : req.quantity();
        Map<String, Object> p = productClient.get(req.productId());
        Object statusObj = p.get("status");
        int pStatus = statusObj == null ? 0 : Integer.parseInt(String.valueOf(statusObj));
        if (pStatus != 1) {
            throw new BizException(400, "商品不在售");
        }
        Long sellerId = Long.valueOf(String.valueOf(p.get("sellerId")));
        if (sellerId.equals(buyer)) {
            throw new BizException(400, "不能购买自己上架的商品");
        }
        int type = Integer.parseInt(String.valueOf(p.get("type")));
        if (type == 0 && qty != 1) {
            throw new BizException(400, "个人商品每次只能购买一件");
        }
        BigDecimal price = ProductClient.price(p);
        BigDecimal total = price.multiply(BigDecimal.valueOf(qty));

        productClient.lock(req.productId(), qty);
        try {
            Order o = new Order();
            o.setOrderNo("SO" + LocalDateTime.now().format(NO_FMT) + ThreadLocalRandom.current().nextInt(1000, 9999));
            o.setBuyerId(buyer);
            o.setSellerId(sellerId);
            o.setTotalAmount(total);
            o.setStatus(0);
            o.setAddressSnapshot(req.receiver() + "|" + req.phone() + "|" + req.region() + "|" + req.detail());
            o.setRemark(req.remark());
            orders.save(o);

            OrderItem it = new OrderItem();
            it.setOrderId(o.getId());
            it.setProductId(req.productId());
            it.setProductName(String.valueOf(p.get("title")));
            it.setProductType(type);
            it.setPrice(price);
            it.setQuantity(qty);
            items.save(it);
            return view(o);
        } catch (RuntimeException e) {
            productClient.release(req.productId(), qty);
            throw e;
        }
    }

    /** UC-12 支付订单：调用支付服务，成功后推进为待发货。 */
    @Transactional
    public Dtos.OrderView pay(Long orderId) {
        Long buyer = UserContext.requireUserId();
        Order o = orders.findByIdAndBuyerIdForUpdate(orderId, buyer).orElseThrow(() -> new BizException(404, "订单不存在"));
        if (o.getStatus() != 0) {
            throw new BizException(400, "订单不是待付款状态");
        }
        Map<String, Object> r = paymentClient.pay(o.getId(), o.getTotalAmount());
        boolean success = r != null && Boolean.TRUE.equals(r.get("success"));
        Payment pay = new Payment();
        pay.setOrderId(o.getId());
        pay.setAmount(o.getTotalAmount());
        pay.setStatus(success ? 1 : 2);
        pay.setTransactionId(r == null ? null : String.valueOf(r.get("transactionId")));
        pay.setPaidAt(success ? LocalDateTime.now() : null);
        payments.save(pay);
        if (!success) {
            throw new BizException(400, "支付失败，订单仍为待付款");
        }
        o.setStatus(1);
        o.setPaidAt(LocalDateTime.now());
        orders.save(o);
        for (OrderItem it : items.findByOrderId(o.getId())) {
            productClient.addSold(it.getProductId(), it.getQuantity() == null ? 1 : it.getQuantity());
        }
        return view(o);
    }

    /** UC-13 撤销订单：未发货可撤销，已付款走退款并释放库存。 */
    @Transactional
    public Dtos.OrderView cancel(Long orderId) {
        Long buyer = UserContext.requireUserId();
        Order o = orders.findByIdAndBuyerIdForUpdate(orderId, buyer).orElseThrow(() -> new BizException(404, "订单不存在"));
        if (o.getStatus() != 0 && o.getStatus() != 1) {
            throw new BizException(400, "当前状态不可撤销");
        }
        boolean paid = o.getStatus() == 1;
        if (paid) {
            paymentClient.refund(o.getId(), o.getTotalAmount());
            markPaymentRefunded(o.getId());
        }
        o.setStatus(4);
        o.setCancelledAt(LocalDateTime.now());
        orders.save(o);
        releaseItems(o);
        return view(o);
    }

    /** UC-18 管理售出订单：卖家填写快递单号发货。 */
    @Transactional
    public Dtos.OrderView ship(Long orderId, Dtos.ShipReq req) {
        Long seller = UserContext.requireUserId();
        Order o = orders.findForUpdateById(orderId).orElseThrow(() -> new BizException(404, "订单不存在"));
        if (!o.getSellerId().equals(seller)) {
            throw new BizException(403, "只有卖家可以发货");
        }
        if (o.getStatus() != 1) {
            throw new BizException(400, "订单不是待发货状态");
        }
        o.setStatus(2);
        o.setCompany(req.company());
        o.setTrackingNo(req.trackingNo());
        o.setShippedAt(LocalDateTime.now());
        orders.save(o);

        // 物流记录由物流服务统一写入（单一写者）。通知必须放在事务提交之后，
        // 否则订单行锁未释放，物流服务回调更新订单时会与这里互相等待。
        runAfterCommit(() -> notifyLogistics(orderId, req.company(), req.trackingNo()));
        return view(o);
    }

    private void runAfterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    /** 通知物流服务建单（失败不影响发货本身）。 */
    private void notifyLogistics(Long orderId, String company, String trackingNo) {
        try {
            org.springframework.web.reactive.function.client.WebClient.create(logisticsUrl).post()
                    .uri("/api/logistics/internal/collect")
                    .bodyValue(Map.of("orderId", orderId, "company", company, "trackingNo", trackingNo))
                    .retrieve().toBodilessEntity().block();
        } catch (Exception ignored) {
            // 物流服务未启动时忽略，买家侧仍能看到订单上的快递单号
        }
    }

    /** UC-15 确认收货：买家确认后订单完成。 */
    @Transactional
    public Dtos.OrderView confirm(Long orderId) {
        Long buyer = UserContext.requireUserId();
        Order o = orders.findByIdAndBuyerIdForUpdate(orderId, buyer).orElseThrow(() -> new BizException(404, "订单不存在"));
        if (o.getStatus() != 2) {
            throw new BizException(400, "订单不是待收货状态");
        }
        o.setStatus(3);
        o.setFinishedAt(LocalDateTime.now());
        orders.save(o);
        logistics.findFirstByOrderIdOrderByIdDesc(orderId).ifPresent(l -> {
            l.setStatus(3);
            l.setCurrentLocation("已签收");
            l.setUpdatedAt(LocalDateTime.now());
            logistics.save(l);
        });
        return view(o);
    }

    public List<Dtos.OrderView> myPurchases(Integer status) {
        Long uid = UserContext.requireUserId();
        return orders.findByBuyerIdOrderByIdDesc(uid).stream()
                .filter(o -> status == null || status.equals(o.getStatus()))
                .map(this::view).toList();
    }

    public List<Dtos.OrderView> mySales(Integer status) {
        Long uid = UserContext.requireUserId();
        return orders.findBySellerIdOrderByIdDesc(uid).stream()
                .filter(o -> status == null || status.equals(o.getStatus()))
                .map(this::view).toList();
    }

    /** 可作为溯源凭证的订单：本人已完成的、订单项全部为企业商品的订单。 */
    public List<Map<String, Object>> traceableOrders(Long userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Order o : orders.findByBuyerIdOrderByIdDesc(userId)) {
            if (o.getStatus() == null || o.getStatus() != 3) {
                continue;
            }
            List<OrderItem> rows = items.findByOrderId(o.getId());
            boolean allCompany = !rows.isEmpty() && rows.stream()
                    .allMatch(i -> i.getProductType() != null && i.getProductType() == 1);
            if (!allCompany) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("totalAmount", o.getTotalAmount());
            m.put("finishedAt", o.getFinishedAt() == null ? "" : o.getFinishedAt().toString().replace('T', ' '));
            m.put("summary", rows.get(0).getProductName()
                    + (rows.size() > 1 ? " 等 " + rows.size() + " 件" : ""));
            out.add(m);
        }
        return out;
    }

    public Dtos.OrderView detail(Long orderId) {
        Long uid = UserContext.requireUserId();
        Order o = orders.findById(orderId).orElseThrow(() -> new BizException(404, "订单不存在"));
        if (!o.getBuyerId().equals(uid) && !o.getSellerId().equals(uid) && !isStaff()) {
            throw new BizException(403, "无权查看该订单");
        }
        return view(o);
    }

    /** 供商品服务调用：判断订单能否作为溯源凭证。 */

    /** 供售后/溯源服务读取的简要信息。 */
    public Map<String, Object> brief(Long orderId) {
        Order o = orders.findById(orderId).orElseThrow(() -> new BizException(404, "订单不存在"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("buyerId", o.getBuyerId());
        m.put("sellerId", o.getSellerId());
        m.put("totalAmount", o.getTotalAmount());
        m.put("status", o.getStatus());
        List<OrderItem> rows = items.findByOrderId(orderId);
        m.put("productId", rows.isEmpty() ? null : rows.get(0).getProductId());
        m.put("productType", rows.isEmpty() ? null : rows.get(0).getProductType());
        return m;
    }

    @Transactional
    public void updateLogistics(Long orderId, Integer status, String location) {
        Order o = orders.findById(orderId).orElseThrow(() -> new BizException(404, "订单不存在"));
        o.setLogisticsStatus(status == null ? o.getLogisticsStatus() : status);
        if (location != null && !location.isBlank()) {
            o.setCurrentLocation(location);
        }
        orders.save(o);
    }

    @Transactional
    public void updateAftersale(Long orderId, String action) {
        Order o = orders.findForUpdateById(orderId).orElseThrow(() -> new BizException(404, "订单不存在"));
        if ("start".equals(action)) {
            if (!List.of(1, 2, 3).contains(o.getStatus())) {
                throw new BizException(400, "订单当前状态不可申请售后");
            }
            o.setStatusBeforeAftersale(o.getStatus());
            o.setStatus(5);
        } else {
            // 退款成功但客户端未收到回执时，允许重试同一动作。
            if ("refunded".equals(action) && o.getStatus() == 6) return;
            if (o.getStatus() != 5) throw new BizException(400, "订单未处于售后中");
            switch (action) {
                case "returning" -> { return; }
                case "restored" -> o.setStatus(o.getStatusBeforeAftersale() == null ? 1 : o.getStatusBeforeAftersale());
                case "refunded" -> {
                    o.setStatus(6);
                    markPaymentRefunded(orderId);
                }
                default -> throw new BizException(400, "未知的售后动作");
            }
        }
        orders.save(o);
    }

    public Map<String, Object> traceCheck(Long orderId, Long userId) {
        Order o = orders.findById(orderId).orElse(null);
        if (o == null) {
            return Map.of("valid", false, "reason", "订单不存在");
        }
        if (!o.getBuyerId().equals(userId)) {
            return Map.of("valid", false, "reason", "订单不属于当前用户");
        }
        if (o.getStatus() != 3) {
            return Map.of("valid", false, "reason", "订单未完成");
        }
        List<OrderItem> list = items.findByOrderId(orderId);
        boolean allCompany = !list.isEmpty() && list.stream().allMatch(i -> i.getProductType() != null && i.getProductType() == 1);
        if (!allCompany) {
            return Map.of("valid", false, "reason", "订单中的商品不是企业商品");
        }
        return Map.of("valid", true, "reason", "ok");
    }

    /** 供商品服务调用：订单能否被当前用户评价。 */
    public boolean reviewable(Long orderId, Long userId) {
        Order o = orders.findById(orderId).orElse(null);
        return o != null && o.getBuyerId().equals(userId) && o.getStatus() == 3;
    }

    /** 供售后/支付回调：把订单推进到指定状态（限制合法流转）。 */
    @Transactional
    public void transit(Long orderId, int to, String note) {
        Order o = orders.findById(orderId).orElseThrow(() -> new BizException(404, "订单不存在"));
        int from = o.getStatus();
        boolean ok = (from == 5 && (to == 6 || to == 3 || to == 2)) || (from == 2 && to == 5);
        if (!ok) {
            throw new BizException(400, "非法状态流转：" + from + " → " + to);
        }
        o.setStatus(to);
        orders.save(o);
    }

    private void markPaymentRefunded(Long orderId) {
        payments.findFirstByOrderIdAndStatus(orderId, 1).ifPresent(p -> {
            p.setStatus(3);
            p.setRefundedAt(LocalDateTime.now());
            payments.save(p);
        });
    }

    private void releaseItems(Order o) {
        for (OrderItem i : items.findByOrderId(o.getId())) {
            productClient.release(i.getProductId(), i.getQuantity() == null ? 1 : i.getQuantity());
        }
    }

    private boolean isStaff() {
        Integer role = UserContext.role();
        return role != null && (role == 2 || role == 3);
    }

    private Dtos.OrderView view(Order o) {
        List<OrderItem> list = items.findByOrderId(o.getId());
        Payment p = payments.findByOrderIdOrderByIdDesc(o.getId()).stream().findFirst().orElse(null);
        LogisticsRecord l = logistics.findFirstByOrderIdOrderByIdDesc(o.getId()).orElse(null);
        if (l == null && o.getTrackingNo() != null) {
            l = new LogisticsRecord();
            l.setOrderId(o.getId());
            l.setCompany(o.getCompany());
            l.setTrackingNo(o.getTrackingNo());
            l.setStatus(o.getLogisticsStatus() == null ? 0 : o.getLogisticsStatus());
            l.setCurrentLocation(o.getCurrentLocation());
        }
        return Dtos.OrderView.of(o, list == null ? new ArrayList<>() : list, p, l, productClient.covers(list));
    }
}
