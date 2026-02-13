package com.orderme.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Refund entity for managing payment refunds
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "refunds", indexes = {
        @Index(name = "idx_refund_payment", columnList = "payment_id"),
        @Index(name = "idx_refund_order", columnList = "order_id"),
        @Index(name = "idx_refund_status", columnList = "status"),
        @Index(name = "idx_refund_reference", columnList = "refundReference", unique = true)
})
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String refundReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RefundStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RefundReason reason;

    @Column(length = 1000)
    private String description;

    // Gateway information
    @Column(length = 200)
    private String gatewayRefundId;

    @Column(columnDefinition = "TEXT")
    private String gatewayResponse;

    // Requested by
    @Column
    private Long requestedBy;

    @Column(length = 200)
    private String requestedByName;

    private LocalDateTime requestedAt;

    // Processed by
    @Column
    private Long processedBy;

    @Column(length = 200)
    private String processedByName;

    private LocalDateTime processedAt;

    // Failure information
    @Column(length = 500)
    private String failureReason;

    // Version for optimistic locking
    @Version
    private Long version;

    // Audit fields
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        requestedAt = LocalDateTime.now();
        if (status == null) {
            status = RefundStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void markAsProcessed(String gatewayRefundId, String response, Long processedById, String processedByName) {
        this.status = RefundStatus.COMPLETED;
        this.gatewayRefundId = gatewayRefundId;
        this.gatewayResponse = response;
        this.processedBy = processedById;
        this.processedByName = processedByName;
        this.processedAt = LocalDateTime.now();
    }

    public void markAsFailed(String reason) {
        this.status = RefundStatus.FAILED;
        this.failureReason = reason;
    }
}
