package com.orderme.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Delivery entity for managing order deliveries
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "deliveries", indexes = {
        @Index(name = "idx_delivery_order", columnList = "order_id", unique = true),
        @Index(name = "idx_delivery_person", columnList = "deliveryPerson_id"),
        @Index(name = "idx_delivery_status", columnList = "status"),
        @Index(name = "idx_delivery_tracking", columnList = "trackingNumber", unique = true)
})
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deliveryPerson_id")
    private DeliveryPerson deliveryPerson;

    @Column(unique = true, nullable = false, length = 50)
    private String trackingNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryStatus status;

    @ManyToOne
    @JoinColumn(name = "pickup_address_id")
    private Address pickupAddress; // Restaurant address

    @ManyToOne
    @JoinColumn(name = "delivery_address_id", nullable = false)
    private Address deliveryAddress; // Customer address

    // Delivery fee
    @Column(precision = 19, scale = 4)
    private BigDecimal deliveryFee;

    // Estimated delivery time
    private LocalDateTime estimatedPickupTime;

    private LocalDateTime estimatedDeliveryTime;

    // Actual times
    private LocalDateTime assignedAt;

    private LocalDateTime pickedUpAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime cancelledAt;

    // GPS tracking
    @Column
    private Double currentLatitude;

    @Column
    private Double currentLongitude;

    private LocalDateTime lastLocationUpdate;

    // Distance in kilometers
    @Column(precision = 10, scale = 2)
    private BigDecimal distance;

    // Delivery instructions
    @Column(length = 1000)
    private String instructions;

    // Proof of delivery
    @Column(length = 500)
    private String proofOfDeliveryImage;

    @Column(length = 255)
    private String recipientName;

    @Column(length = 500)
    private String deliveryNotes;

    // Cancellation/Failure reason
    @Column(length = 500)
    private String cancellationReason;

    // Rating
    @Column(precision = 2, scale = 1)
    private BigDecimal rating;

    @Column(length = 1000)
    private String ratingComment;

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
        if (status == null) {
            status = DeliveryStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Business methods
    public boolean isDelivered() {
        return status == DeliveryStatus.DELIVERED;
    }

    public boolean canBeCancelled() {
        return status == DeliveryStatus.PENDING || status == DeliveryStatus.ASSIGNED;
    }

    public void assignTo(DeliveryPerson person) {
        this.deliveryPerson = person;
        this.status = DeliveryStatus.ASSIGNED;
        this.assignedAt = LocalDateTime.now();
    }

    public void markAsPickedUp() {
        this.status = DeliveryStatus.PICKED_UP;
        this.pickedUpAt = LocalDateTime.now();
    }

    public void markAsDelivered() {
        this.status = DeliveryStatus.DELIVERED;
        this.deliveredAt = LocalDateTime.now();
    }

    public void cancel(String reason) {
        this.status = DeliveryStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
        this.cancellationReason = reason;
    }
}
