package com.snow.trade.product.service;

import com.snow.trade.common.BizException;
import com.snow.trade.common.UserContext;
import com.snow.trade.product.client.OrderClient;
import com.snow.trade.product.dto.Dtos;
import com.snow.trade.product.entity.Product;
import com.snow.trade.product.entity.Review;
import com.snow.trade.product.entity.TraceabilityLink;
import com.snow.trade.product.repo.ProductRepository;
import com.snow.trade.product.repo.ReviewRepository;
import com.snow.trade.product.repo.TraceabilityLinkRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    /** 平台统一商品标签：既用于发布时选择，也用于买家快捷筛选。 */
    public static final List<String> TAGS = List.of(
            "手机", "电脑", "数码配件", "家电", "百货", "食品", "水果",
            "服饰", "鞋包", "图书", "美妆", "母婴", "运动", "家居", "其他");

    private final ProductRepository products;
    private final ReviewRepository reviews;
    private final TraceabilityLinkRepository links;
    private final OrderClient orderClient;

    public ProductService(ProductRepository products, ReviewRepository reviews,
                          TraceabilityLinkRepository links, OrderClient orderClient) {
        this.products = products;
        this.reviews = reviews;
        this.links = links;
        this.orderClient = orderClient;
    }

    /** UC-03 搜索商品 / UC-04 列表页：仅展示上架中商品。 */
    public Dtos.PageResp<Dtos.ProductView> search(String keyword, String category, String tag, Integer type,
                                                  Integer itemCondition, Boolean traceable, String condition,
                                                  BigDecimal minPrice, BigDecimal maxPrice, String sort,
                                                  int page, int size) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.isFalse(root.get("deleted")));
            ps.add(cb.equal(root.get("status"), 1));
            if (keyword != null && !keyword.isBlank()) {
                String kw = "%" + keyword.trim() + "%";
                ps.add(cb.or(cb.like(root.get("title"), kw), cb.like(root.get("tags"), kw)));
            }
            if (category != null && !category.isBlank()) {
                ps.add(cb.equal(root.get("category"), category.trim()));
            }
            if (tag != null && !tag.isBlank() && !"推荐".equals(tag)) {
                ps.add(cb.like(root.get("tags"), "%" + tag.trim() + "%"));
            }
            if (type != null) {
                ps.add(cb.equal(root.get("type"), type));
            }
            if (itemCondition != null) {
                ps.add(cb.equal(root.get("itemCondition"), itemCondition));
            }
            if (traceable != null) {
                ps.add(cb.equal(root.get("traceable"), traceable));
            }
            if ("new".equals(condition)) {
                ps.add(cb.equal(root.get("itemCondition"), 1));
            } else if ("used".equals(condition)) {
                ps.add(cb.greaterThan(root.get("itemCondition"), 1));
            }
            if (minPrice != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                ps.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Sort s = switch (sort == null ? "latest" : sort) {
            case "priceAsc" -> Sort.by(Sort.Direction.ASC, "price");
            case "priceDesc" -> Sort.by(Sort.Direction.DESC, "price");
            case "sales" -> Sort.by(Sort.Direction.DESC, "soldCount");
            case "rating" -> Sort.by(Sort.Direction.DESC, "ratingAvg");
            default -> Sort.by(Sort.Direction.DESC, "id");
        };
        Page<Product> p = products.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 60), s));
        List<Dtos.ProductView> list = p.getContent().stream().map(x -> Dtos.ProductView.of(x, sourceOrderId(x.getId()))).toList();
        return new Dtos.PageResp<>(list, p.getTotalElements(), page, size);
    }

    /** UC-04 查看商品详情：附带溯源信息与历史评价。 */
    public Map<String, Object> detail(Long id) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        List<Dtos.ReviewView> rs = reviews.findByProductIdOrderByIdDesc(id).stream().map(Dtos.ReviewView::of).toList();
        double avg = rs.stream().mapToInt(Dtos.ReviewView::rating).average().orElse(0);
        return Map.of(
                "product", Dtos.ProductView.of(p, sourceOrderId(id)),
                "reviews", rs,
                "ratingAvg", Math.round(avg * 10) / 10.0,
                "reviewCount", rs.size(),
                "sellerName", "卖家 #" + p.getSellerId());
    }

    public List<Dtos.ReviewView> reviews(Long productId) {
        return reviews.findByProductIdOrderByIdDesc(productId).stream().map(Dtos.ReviewView::of).toList();
    }

    /** 首页快捷筛选用的分类（来自已有商品，按数量排序）。 */
    public List<String> categories() {
        return products.findCategories();
    }

    public List<String> tags() {
        return TAGS;
    }

    public List<Dtos.ProductView> mine() {
        Long uid = UserContext.requireUserId();
        return products.findBySellerIdAndDeletedFalseOrderByIdDesc(uid).stream()
                .map(p -> Dtos.ProductView.of(p, sourceOrderId(p.getId()))).toList();
    }

    /** 按 id 批量取商品（收藏夹、订单详情用）。 */
    public List<Dtos.ProductView> byIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return products.findAllById(ids).stream()
                .filter(p -> !Boolean.TRUE.equals(p.getDeleted()) && p.getStatus() != null && p.getStatus() != 0)
                .map(p -> Dtos.ProductView.of(p, sourceOrderId(p.getId())))
                .sorted(Comparator.comparing(Dtos.ProductView::id))
                .toList();
    }

    /** UC-08 上架商品：个人/企业商品，可选关联历史订单形成溯源。 */
    @Transactional
    public Dtos.ProductView create(Dtos.CreateReq req) {
        Long uid = UserContext.requireUserId();
        Integer role = UserContext.role();
        int type = req.type() == null ? 0 : req.type();
        if (type == 1 && (role == null || role < 1)) {
            throw new BizException(403, "企业商品需要先成为企业卖家");
        }
        List<String> images = normalizeImages(req.images(), req.videoUrl());
        Product p = new Product();
        p.setSellerId(uid);
        p.setTitle(req.title().trim());
        p.setDescription(req.description());
        p.setCategory(req.category() == null || req.category().isBlank() ? "其他" : req.category().trim());
        p.setPrice(req.price());
        p.setItemCondition(req.itemCondition() == null ? 2 : req.itemCondition());
        p.setType(type);
        p.setStatus(0);
        p.setStock(type == 1 ? (req.stock() == null ? 1 : req.stock()) : 1);
        p.setImages(String.join(",", images));
        p.setCoverUrl(images.isEmpty() ? null : images.get(0));
        p.setVideoUrl(blankToNull(req.videoUrl()));
        p.setTags(normalizeTags(req.tags()));
        p.setTraceable(false);
        products.save(p);

        if (req.traceableOrderId() != null) {
            if (links.existsBySourceOrderId(req.traceableOrderId())) {
                throw new BizException(400, "该订单已被其它商品用作溯源凭证");
            }
            Map<String, Object> check = orderClient.traceCheck(req.traceableOrderId(), uid);
            boolean valid = check != null && Boolean.TRUE.equals(check.get("valid"));
            if (!valid) {
                String reason = check == null ? "无法校验该订单" : String.valueOf(check.getOrDefault("reason", "订单不满足溯源条件"));
                throw new BizException(400, "溯源校验未通过：" + reason);
            }
            TraceabilityLink link = new TraceabilityLink();
            link.setProductId(p.getId());
            link.setSourceOrderId(req.traceableOrderId());
            links.save(link);
            p.setTraceable(true);
            products.save(p);
        }
        return Dtos.ProductView.of(p, sourceOrderId(p.getId()));
    }

    /** 用户编辑自己的商品，编辑后重新进入待审核。 */
    @Transactional
    public Dtos.ProductView update(Long id, Dtos.UpdateReq req) {
        Long uid = UserContext.requireUserId();
        Product p = own(id, uid);
        if (p.getStatus() != null && p.getStatus() == 4) {
            throw new BizException(400, "已售出的商品不能编辑");
        }
        List<String> images = normalizeImages(req.images(), req.videoUrl());
        p.setTitle(req.title().trim());
        p.setDescription(req.description());
        if (req.category() != null && !req.category().isBlank()) {
            p.setCategory(req.category().trim());
        }
        p.setPrice(req.price());
        if (req.itemCondition() != null) {
            p.setItemCondition(req.itemCondition());
        }
        if (req.stock() != null && p.getType() != null && p.getType() == 1) {
            p.setStock(req.stock());
        }
        p.setImages(String.join(",", images));
        p.setCoverUrl(images.isEmpty() ? null : images.get(0));
        p.setVideoUrl(blankToNull(req.videoUrl()));
        p.setTags(normalizeTags(req.tags()));
        p.setStatus(0);
        p.setRejectReason(null);
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
        return Dtos.ProductView.of(p, sourceOrderId(p.getId()));
    }

    /** UC-09 下架商品（卖家本人）。 */
    @Transactional
    public Dtos.ProductView offShelf(Long id) {
        Long uid = UserContext.requireUserId();
        Product p = own(id, uid);
        if (p.getStatus() != null && p.getStatus() == 4) {
            throw new BizException(400, "已售出的商品不能下架");
        }
        p.setStatus(2);
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
        return Dtos.ProductView.of(p, sourceOrderId(p.getId()));
    }

    public List<Dtos.ProductView> pending() {
        return products.findByStatusAndDeletedFalseOrderByIdDesc(0).stream()
                .map(p -> Dtos.ProductView.of(p, sourceOrderId(p.getId()))).toList();
    }

    /** UC-21 审核商品上架申请。 */
    @Transactional
    public Dtos.ProductView audit(Long id, Dtos.AuditReq req) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (p.getStatus() != null && p.getStatus() != 0) {
            throw new BizException(400, "该商品不处于待审核状态");
        }
        if (req.approve()) {
            p.setStatus(1);
            p.setRejectReason(null);
        } else {
            p.setStatus(3);
            p.setRejectReason(req.reason() == null || req.reason().isBlank() ? "不符合上架要求" : req.reason());
        }
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
        return Dtos.ProductView.of(p, sourceOrderId(id));
    }

    /** 管理台：按状态与关键字列出商品（status 为 null 时返回全部）。 */
    public List<Dtos.ProductView> manage(Integer status, String keyword) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return products.findForAdmin(status, kw, PageRequest.of(0, 100)).stream()
                .map(p -> Dtos.ProductView.of(p, sourceOrderId(p.getId()))).toList();
    }

    /** 管理员恢复上架（把强制下架的商品改回在售）。 */
    @Transactional
    public Dtos.ProductView restore(Long id) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (p.getStatus() == null || p.getStatus() != 2) {
            throw new BizException(400, "只有已下架的商品可以恢复上架");
        }
        p.setStatus(1);
        p.setRejectReason(null);
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
        return Dtos.ProductView.of(p, sourceOrderId(id));
    }

    /** 管理员强制下架违规商品。 */
    @Transactional
    public Dtos.ProductView forceOffShelf(Long id, String reason) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        p.setStatus(2);
        p.setRejectReason(reason);
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
        return Dtos.ProductView.of(p, sourceOrderId(id));
    }

    /** UC-15 评价：交易完成后由买家提交。 */
    @Transactional
    public Dtos.ReviewView review(Dtos.ReviewCreateReq req) {
        Long uid = UserContext.requireUserId();
        if (reviews.existsByOrderId(req.orderId())) {
            throw new BizException(400, "该订单已评价");
        }
        if (!orderClient.reviewable(req.orderId(), uid)) {
            throw new BizException(400, "只有已完成订单的买家可以评价");
        }
        Review r = new Review();
        r.setOrderId(req.orderId());
        r.setProductId(req.productId());
        r.setReviewerId(uid);
        r.setRating(req.rating());
        r.setContent(req.content());
        reviews.save(r);
        refreshRating(req.productId());
        return Dtos.ReviewView.of(r);
    }

    /** 已评价过的订单 id（前端用来判断「待评价」）。 */
    public List<Long> reviewedOrders(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return reviews.findByOrderIdIn(orderIds).stream().map(Review::getOrderId).toList();
    }

    /** 可作为溯源凭证的订单：本人已完成的企业商品订单，且未被其它商品占用。 */
    public List<Dtos.TraceOrder> traceableOrders() {
        Long uid = UserContext.requireUserId();
        List<Map<String, Object>> rows = orderClient.traceable(uid);
        List<Dtos.TraceOrder> out = new ArrayList<>();
        for (Map<String, Object> m : rows) {
            Long oid = Long.valueOf(String.valueOf(m.get("id")));
            out.add(new Dtos.TraceOrder(oid,
                    String.valueOf(m.getOrDefault("orderNo", "")),
                    new BigDecimal(String.valueOf(m.getOrDefault("totalAmount", "0"))),
                    String.valueOf(m.getOrDefault("finishedAt", "")),
                    String.valueOf(m.getOrDefault("summary", "")),
                    links.existsBySourceOrderId(oid)));
        }
        return out;
    }

    /** 订单支付成功后累计销量（供「按销量」排序）。 */
    @Transactional
    public void addSold(Long productId, int qty) {
        products.findById(productId).ifPresent(p -> {
            p.setSoldCount((p.getSoldCount() == null ? 0 : p.getSoldCount()) + qty);
            products.save(p);
        });
    }

    /** 图片与视频的基础约束：至少 1 张图、最多 9 个文件、视频最多 1 个。 */
    private List<String> normalizeImages(List<String> images, String videoUrl) {
        List<String> list = images == null ? List.of()
                : images.stream().map(this::blankToNull).filter(x -> x != null && !x.isBlank()).distinct().toList();
        if (list.isEmpty()) {
            throw new BizException(400, "请至少上传 1 张商品图片");
        }
        int total = list.size() + (blankToNull(videoUrl) == null ? 0 : 1);
        if (total > 9) {
            throw new BizException(400, "图片与视频合计最多 9 个");
        }
        return list;
    }

    private String normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "其他";
        }
        List<String> picked = tags.stream().map(String::trim).filter(x -> !x.isEmpty()).distinct().limit(5).toList();
        return picked.isEmpty() ? "其他" : String.join(",", picked);
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void refreshRating(Long productId) {
        List<Review> rs = reviews.findByProductIdOrderByIdDesc(productId);
        double avg = rs.stream().mapToInt(Review::getRating).average().orElse(0);
        products.findById(productId).ifPresent(p -> {
            p.setRatingAvg(BigDecimal.valueOf(Math.round(avg * 10) / 10.0));
            p.setRatingCount(rs.size());
            products.save(p);
        });
    }

    private Product own(Long id, Long uid) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (!p.getSellerId().equals(uid)) {
            throw new BizException(403, "只能操作自己发布的商品");
        }
        return p;
    }

    private Long sourceOrderId(Long productId) {
        return links.findByProductId(productId).map(TraceabilityLink::getSourceOrderId).orElse(null);
    }

    public Dtos.InternalProduct internal(Long id) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        return new Dtos.InternalProduct(p.getId(), p.getSellerId(), p.getTitle(), p.getPrice(), p.getType(),
                p.getStatus(), p.getStock(), p.getTraceable());
    }

    /** 供订单服务调用：原子扣库存。 */
    @Transactional
    public void lock(Long id, int qty) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (p.getStatus() == null || p.getStatus() != 1) {
            throw new BizException(400, "商品不在售");
        }
        int changed = p.getType() != null && p.getType() == 1
                ? products.deductStock(id, qty, LocalDateTime.now())
                : products.markSoldOutAny(id, LocalDateTime.now());
        if (changed == 0) {
            throw new BizException(400, p.getType() != null && p.getType() == 1 ? "库存不足" : "商品已被其他买家下单");
        }
        products.markSoldOut(id, LocalDateTime.now());
    }

    /** 供订单服务调用：归还库存。 */
    @Transactional
    public void release(Long id, int qty) {
        products.addStock(id, qty, LocalDateTime.now());
        products.restoreOnSale(id, LocalDateTime.now());
    }
}
