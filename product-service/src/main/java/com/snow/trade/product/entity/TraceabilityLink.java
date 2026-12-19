package com.snow.trade.product.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 商品与源订单的溯源关联（订单溯源的核心证据）。
 */
@Entity
@Table(name = "traceability_links", indexes = {
        @Index(name = "uk_tl_product", columnList = "product_id", unique = true),
        @Index(name = "uk_tl_source_order", columnList = "source_order_id", unique = true)
})
public class TraceabilityLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, unique = true)
    private Long productId;

    @Column(name = "source_order_id", nullable = false, unique = true)
    private Long sourceOrderId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Long getSourceOrderId() { return sourceOrderId; }
    public void setSourceOrderId(Long sourceOrderId) { this.sourceOrderId = sourceOrderId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
