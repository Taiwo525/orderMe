package com.orderme.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Order status history entity for tracking order status changes
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "order_status_history", indexes = {
        @Index(name = "idx_osh_order", columnList = "order_id"),
        @Index(name = "idx_osh_status", columnList = "status"),
        @Index(name = "idx_osh_timestamp", columnList = "timestamp")
})
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus toStatus;

    @Column(length = 1000)
    private String reason;

    @Column(length = 1000)
    private String notes;

    // Who made the change
    @Column
    private Long changedBy;

    @Column(length = 200)
    private String changedByName;

    @Column(length = 50)
    private String changedByRole;

    // Metadata
    @Column(columnDefinition = "TEXT")
    private String metadata;

    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}
