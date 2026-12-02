package com.snow.trade.product.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品（企业商品 / 个人商品），对应需求文档表 2-7-4。
 */
@Entity
@Table(name = "products", indexes = {
        @Index(name = "idx_products_seller", columnList = "seller_id,status"),
        @Index(name = "idx_products_search", columnList = "status,category,type"),
        @Index(name = "idx_products_traceable", columnList = "traceable")
})
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(length = 40)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** 1 全新 / 2 几乎全新 / 3 轻微使用 / 4 明显使用 */
    @Column(name = "item_condition", nullable = false)
    private Integer itemCondition = 2;

    /** 0 个人商品 / 1 企业商品 */
    @Column(nullable = false)
    private Integer type = 0;

    /** 0 待审核 / 1 上架 / 2 下架 / 3 审核驳回 / 4 已售出 */
    @Column(nullable = false)
    private Integer status = 0;

    @Column(nullable = false)
    private Integer stock = 1;

    @Column(nullable = false)
    private Boolean traceable = Boolean.FALSE;

    @Column(name = "reject_reason", length = 200)
    private String rejectReason;

    @Column(name = "cover_url", length = 255)
    private String coverUrl;

    @Column(nullable = false)
    private Boolean deleted = Boolean.FALSE;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getItemCondition() { return itemCondition; }
    public void setItemCondition(Integer itemCondition) { this.itemCondition = itemCondition; }
    public Integer getType() { return type; }
    public void setType(Integer type) { this.type = type; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Boolean getTraceable() { return traceable; }
    public void setTraceable(Boolean traceable) { this.traceable = traceable; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
