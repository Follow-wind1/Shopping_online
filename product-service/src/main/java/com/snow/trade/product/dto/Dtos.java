package com.snow.trade.product.dto;

import com.snow.trade.product.entity.Product;
import com.snow.trade.product.entity.Review;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    public record CreateReq(
            @NotBlank(message = "标题不能为空") @Size(max = 60, message = "标题最长 60 字") String title,
            @Size(max = 2000, message = "描述最长 2000 字") String description,
            @Size(max = 20, message = "分类最长 20 字") String category,
            @NotNull(message = "价格不能为空") @DecimalMin(value = "0.01", message = "价格必须大于 0") BigDecimal price,
            @Min(value = 1, message = "成色取值 1-4") @Max(value = 4, message = "成色取值 1-4") Integer itemCondition,
            @NotNull(message = "商品类型不能为空") @Min(0) @Max(1) Integer type,
            @Min(value = 1, message = "库存至少为 1") Integer stock,
            List<String> images,
            String videoUrl,
            List<String> tags,
            Long traceableOrderId) {
    }

    public record UpdateReq(
            @NotBlank(message = "标题不能为空") @Size(max = 60) String title,
            @Size(max = 2000) String description,
            @Size(max = 20) String category,
            @NotNull @DecimalMin(value = "0.01", message = "价格必须大于 0") BigDecimal price,
            @Min(1) @Max(4) Integer itemCondition,
            @Min(value = 1, message = "库存至少为 1") Integer stock,
            List<String> images,
            String videoUrl,
            List<String> tags) {
    }

    public record AuditReq(boolean approve, @Size(max = 200) String reason) {
    }

    public record ReviewCreateReq(
            @NotNull(message = "订单不能为空") Long orderId,
            @NotNull(message = "商品不能为空") Long productId,
            @NotNull(message = "评分不能为空") @Min(value = 1, message = "评分为 1-5") @Max(value = 5, message = "评分为 1-5") Integer rating,
            @Size(max = 500, message = "评价最长 500 字") String content) {
    }

    public record ProductView(
            Long id, Long sellerId, String title, String category, BigDecimal price,
            Integer itemCondition, String conditionName, Integer type, String typeName,
            Integer status, String statusName, Integer stock, Boolean traceable, String rejectReason,
            List<String> images, String videoUrl, List<String> tags, String coverUrl,
            String description, Integer soldCount, BigDecimal ratingAvg, Integer ratingCount,
            LocalDateTime createdAt, Long sourceOrderId) {

        public static ProductView of(Product p, Long sourceOrderId) {
            return new ProductView(p.getId(), p.getSellerId(), p.getTitle(), p.getCategory(), p.getPrice(),
                    p.getItemCondition(), conditionName(p.getItemCondition()),
                    p.getType(), p.getType() != null && p.getType() == 1 ? "企业商品" : "个人商品",
                    p.getStatus(), statusName(p.getStatus()), p.getStock(), p.getTraceable(), p.getRejectReason(),
                    split(p.getImages()), p.getVideoUrl(), split(p.getTags()), p.getCoverUrl(),
                    p.getDescription(), p.getSoldCount(), p.getRatingAvg(), p.getRatingCount(),
                    p.getCreatedAt(), sourceOrderId);
        }

        public static List<String> split(String s) {
            if (s == null || s.isBlank()) {
                return List.of();
            }
            return List.of(s.split(",")).stream().map(String::trim).filter(x -> !x.isEmpty()).toList();
        }

        public static String conditionName(Integer c) {
            if (c == null) {
                return "";
            }
            return switch (c) {
                case 1 -> "全新";
                case 2 -> "几乎全新";
                case 3 -> "轻微使用";
                case 4 -> "明显使用";
                default -> "";
            };
        }

        public static String statusName(Integer s) {
            if (s == null) {
                return "";
            }
            return switch (s) {
                case 0 -> "待审核";
                case 1 -> "上架中";
                case 2 -> "已下架";
                case 3 -> "审核驳回";
                case 4 -> "已售出";
                default -> "";
            };
        }
    }

    public record ReviewView(Long id, Long orderId, Long productId, Long reviewerId, Integer rating,
                             String content, LocalDateTime createdAt) {

        public static ReviewView of(Review r) {
            return new ReviewView(r.getId(), r.getOrderId(), r.getProductId(), r.getReviewerId(), r.getRating(),
                    r.getContent(), r.getCreatedAt());
        }
    }

    public record PageResp<T>(List<T> list, long total, int page, int size) {
    }

    public record InternalProduct(Long id, Long sellerId, String title, BigDecimal price, Integer type,
                                  Integer status, Integer stock, Boolean traceable) {
    }

    /** 可作为溯源凭证的订单。 */
    public record TraceOrder(Long id, String orderNo, BigDecimal totalAmount, String finishedAt,
                             String summary, boolean used) {
    }

    public record UploadResp(String url) {
    }
}
