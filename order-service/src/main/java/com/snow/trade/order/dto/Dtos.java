package com.snow.trade.order.dto;

import com.snow.trade.order.entity.LogisticsRecord;
import com.snow.trade.order.entity.Order;
import com.snow.trade.order.entity.OrderItem;
import com.snow.trade.order.entity.Payment;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    public record CreateReq(
            @NotNull(message = "商品不能为空") Long productId,
            @Min(value = 1, message = "数量至少为 1") Integer quantity,
            @NotBlank(message = "收货地址不能为空") @Size(max = 200) String receiver,
            @NotBlank(message = "联系电话不能为空") @Size(max = 20) String phone,
            @NotBlank(message = "所在地区不能为空") @Size(max = 60) String region,
            @NotBlank(message = "详细地址不能为空") @Size(max = 120) String detail,
            @Size(max = 200) String remark) {
    }

    public record ShipReq(
            @NotBlank(message = "快递公司不能为空") @Size(max = 40) String company,
            @NotBlank(message = "快递单号不能为空") @Size(max = 64) String trackingNo) {
    }

    public record CancelReq(@Size(max = 100) String reason) {
    }

    public record ItemView(Long productId, String productName, Integer productType, BigDecimal price, Integer quantity,
                           String coverUrl) {
        public static ItemView of(OrderItem i, String coverUrl) {
            return new ItemView(i.getProductId(), i.getProductName(), i.getProductType(), i.getPrice(), i.getQuantity(), coverUrl);
        }
    }

    public record PaymentView(Long id, BigDecimal amount, Integer status, String statusName,
                              String transactionId, LocalDateTime paidAt) {
        public static PaymentView of(Payment p) {
            return new PaymentView(p.getId(), p.getAmount(), p.getStatus(), paymentStatus(p.getStatus()),
                    p.getTransactionId(), p.getPaidAt());
        }

        static String paymentStatus(Integer s) {
            return switch (s == null ? 0 : s) {
                case 0 -> "待支付";
                case 1 -> "支付成功";
                case 2 -> "支付失败";
                case 3 -> "已退款";
                default -> "";
            };
        }
    }

    public record LogisticsView(String company, String trackingNo, String currentLocation, Integer status) {
        public static LogisticsView of(LogisticsRecord l) {
            return l == null ? null : new LogisticsView(l.getCompany(), l.getTrackingNo(), l.getCurrentLocation(), l.getStatus());
        }
    }

    public record OrderView(Long id, String orderNo, Long buyerId, Long sellerId, BigDecimal totalAmount,
                            Integer status, String statusName, String addressSnapshot, String remark,
                            String trackingNo, String company, LocalDateTime createdAt, LocalDateTime paidAt,
                            LocalDateTime shippedAt, LocalDateTime finishedAt, LocalDateTime cancelledAt,
                            List<ItemView> items, PaymentView payment, LogisticsView logistics,
                            Integer logisticsStatus, String currentLocation) {

        public static OrderView of(Order o, List<OrderItem> items, Payment payment, LogisticsRecord logistics,
                                   java.util.Map<Long, String> covers) {
            return new OrderView(o.getId(), o.getOrderNo(), o.getBuyerId(), o.getSellerId(), o.getTotalAmount(),
                    o.getStatus(), statusName(o.getStatus()), o.getAddressSnapshot(), o.getRemark(), o.getTrackingNo(),
                    o.getCompany(), o.getCreatedAt(), o.getPaidAt(), o.getShippedAt(), o.getFinishedAt(),
                    o.getCancelledAt(),
                    items.stream().map(i -> ItemView.of(i, covers == null ? null : covers.get(i.getProductId()))).toList(),
                    payment == null ? null : PaymentView.of(payment), LogisticsView.of(logistics),
                    o.getLogisticsStatus(), o.getCurrentLocation());
        }

        public static String statusName(Integer s) {
            return switch (s == null ? 0 : s) {
                case 0 -> "待付款";
                case 1 -> "待发货";
                case 2 -> "待收货";
                case 3 -> "已完成";
                case 4 -> "已撤销";
                case 5 -> "售后中";
                case 6 -> "已退款";
                default -> "";
            };
        }
    }
}
