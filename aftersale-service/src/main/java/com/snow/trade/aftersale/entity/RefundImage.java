package com.snow.trade.aftersale.entity;

import jakarta.persistence.*;

/** 凭证与工单在同一数据库事务中保存，不走公开的商品静态文件目录。 */
@Entity
@Table(name = "refund_images", uniqueConstraints = @UniqueConstraint(columnNames = {"request_id", "position_no"}))
public class RefundImage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false)
    private Long requestId;

    @Column(name = "position_no", nullable = false)
    private int position;

    @Column(nullable = false, length = 20)
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] content;

    protected RefundImage() { }

    public RefundImage(Long requestId, int position, String contentType, byte[] content) {
        this.requestId = requestId;
        this.position = position;
        this.contentType = contentType;
        this.content = content;
    }

    public String getContentType() { return contentType; }
    public byte[] getContent() { return content; }
}
