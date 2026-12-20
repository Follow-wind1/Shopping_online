package com.snow.trade.aftersale.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "refund_requests")
public class RefundRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "applicant_id", nullable = false)
    private Long applicantId;

    @Column(name = "seller_id")
    private Long sellerId;

    @Column(nullable = false)
    private Integer type = 0;

    @Column(nullable = false, length = 300)
    private String reason;

    @Column(name = "evidence_url", length = 255)
    private String evidenceUrl;

    /** 历史工单没有上传凭证和退货记录，允许这些列为空。 */
    @Column(name = "image_count")
    private Integer imageCount;

    @Column(name = "return_tracking_no", length = 64)
    private String returnTrackingNo;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    /** 0 待处理 1 已退款 2 退货退款中 3 已驳回 4 已关闭 */
    @Column(nullable = false)
    private Integer status = 0;

    @Column(length = 300)
    private String remark;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getApplicantId() { return applicantId; }
    public void setApplicantId(Long applicantId) { this.applicantId = applicantId; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public Integer getType() { return type; }
    public void setType(Integer type) { this.type = type; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getEvidenceUrl() { return evidenceUrl; }
    public void setEvidenceUrl(String evidenceUrl) { this.evidenceUrl = evidenceUrl; }
    public int getImageCount() { return imageCount == null ? 0 : imageCount; }
    public void setImageCount(int count) { this.imageCount = count; }
    public String getReturnTrackingNo() { return returnTrackingNo; }
    public void setReturnTrackingNo(String no) { this.returnTrackingNo = no; }
    public LocalDateTime getReturnedAt() { return returnedAt; }
    public void setReturnedAt(LocalDateTime at) { this.returnedAt = at; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime at) { this.receivedAt = at; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}
