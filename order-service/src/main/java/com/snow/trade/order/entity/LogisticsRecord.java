package com.snow.trade.order.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 物流记录：卖家填单发货后生成，模拟物流系统后续更新位置与状态。
 */
@Entity
@Table(name = "logistics_records", indexes = @Index(name = "idx_logistics_order", columnList = "order_id"))
public class LogisticsRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "tracking_no", nullable = false, length = 64)
    private String trackingNo;

    @Column(length = 40)
    private String company;

    @Column(name = "current_location", length = 120)
    private String currentLocation;

    /** 0 已揽收 / 1 运输中 / 2 派送中 / 3 已签收 */
    @Column(nullable = false)
    private Integer status = 0;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getTrackingNo() { return trackingNo; }
    public void setTrackingNo(String trackingNo) { this.trackingNo = trackingNo; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getCurrentLocation() { return currentLocation; }
    public void setCurrentLocation(String currentLocation) { this.currentLocation = currentLocation; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
