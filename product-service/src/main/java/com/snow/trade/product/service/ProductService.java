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
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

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
    public Dtos.PageResp<Dtos.ProductView> search(String keyword, String category, Integer type, Boolean traceable,
                                                  BigDecimal minPrice, BigDecimal maxPrice, String sort,
                                                  int page, int size) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.isFalse(root.get("deleted")));
            ps.add(cb.equal(root.get("status"), 1));
            if (keyword != null && !keyword.isBlank()) {
                ps.add(cb.like(root.get("title"), "%" + keyword.trim() + "%"));
            }
            if (category != null && !category.isBlank()) {
                ps.add(cb.equal(root.get("category"), category.trim()));
            }
            if (type != null) {
                ps.add(cb.equal(root.get("type"), type));
            }
            if (traceable != null) {
                ps.add(cb.equal(root.get("traceable"), traceable));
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
                "reviewCount", rs.size());
    }

    public List<Dtos.ReviewView> reviews(Long productId) {
        return reviews.findByProductIdOrderByIdDesc(productId).stream().map(Dtos.ReviewView::of).toList();
    }

    public List<String> categories() {
        return products.findCategories();
    }

    public List<Dtos.ProductView> mine() {
        Long uid = UserContext.requireUserId();
        return products.findBySellerIdAndDeletedFalseOrderByIdDesc(uid).stream()
                .map(p -> Dtos.ProductView.of(p, sourceOrderId(p.getId()))).toList();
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
        p.setCoverUrl(req.coverUrl());
        p.setTraceable(false);
        products.save(p);

        if (req.traceableOrderId() != null) {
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
        p.setCoverUrl(req.coverUrl());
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
        return Dtos.ReviewView.of(r);
    }

    // ---------- 供订单服务调用的内部能力 ----------

    public Dtos.InternalProduct internal(Long id) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        return new Dtos.InternalProduct(p.getId(), p.getSellerId(), p.getTitle(), p.getPrice(),
                p.getType(), p.getStatus(), p.getStock(), p.getTraceable());
    }

    /** 下单锁库存：企业商品扣库存，个人商品置为已售出（等价于一次 CAS）。 */
    @Transactional
    public void lock(Long id, int qty) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (p.getStatus() == null || p.getStatus() != 1) {
            throw new BizException(400, "商品不在售");
        }
        if (p.getType() != null && p.getType() == 1) {
            if (p.getStock() == null || p.getStock() < qty) {
                throw new BizException(400, "库存不足");
            }
            p.setStock(p.getStock() - qty);
            if (p.getStock() <= 0) {
                p.setStatus(4);
            }
        } else {
            p.setStatus(4);
        }
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
    }

    /** 撤销订单/支付失败时释放锁定。 */
    @Transactional
    public void release(Long id, int qty) {
        Product p = products.findById(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (p.getType() != null && p.getType() == 1) {
            p.setStock((p.getStock() == null ? 0 : p.getStock()) + qty);
            if (p.getStatus() != null && p.getStatus() == 4) {
                p.setStatus(1);
            }
        } else if (p.getStatus() != null && p.getStatus() == 4) {
            p.setStatus(1);
        }
        p.setUpdatedAt(LocalDateTime.now());
        products.save(p);
    }

    private Product own(Long id, Long uid) {
        Product p = products.findByIdAndDeletedFalse(id).orElseThrow(() -> new BizException(404, "商品不存在"));
        if (!p.getSellerId().equals(uid)) {
            throw new BizException(403, "只能操作自己上架的商品");
        }
        return p;
    }

    private Long sourceOrderId(Long productId) {
        return links.findByProductId(productId).map(TraceabilityLink::getSourceOrderId).orElse(null);
    }
}
