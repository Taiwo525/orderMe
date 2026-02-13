package com.orderme.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Review entity for order and restaurant reviews
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "reviews", indexes = {
        @Index(name = "idx_review_order", columnList = "order_id"),
        @Index(name = "idx_review_restaurant", columnList = "restaurant_id"),
        @Index(name = "idx_review_user", columnList = "user_id"),
        @Index(name = "idx_review_rating", columnList = "rating"),
        @Index(name = "idx_review_created", columnList = "createdAt")
})
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_person_id")
    private DeliveryPerson deliveryPerson;

    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must not exceed 5")
    @Column(nullable = false)
    private Integer rating;

    // Detailed ratings
    @Min(value = 1)
    @Max(value = 5)
    @Column
    private Integer foodQualityRating;

    @Min(value = 1)
    @Max(value = 5)
    @Column
    private Integer deliverySpeedRating;

    @Min(value = 1)
    @Max(value = 5)
    @Column
    private Integer packagingRating;

    @Column(length = 2000)
    private String comment;

    @Builder.Default
    @Column(nullable = false)
    private Boolean helpful = false;

    @Builder.Default
    @Column(nullable = false)
    private Integer helpfulCount = 0;

    // Restaurant response
    @Column(length = 2000)
    private String restaurantResponse;

    private LocalDateTime restaurantRespondedAt;

    // Moderation
    @Builder.Default
    @Column(nullable = false)
    private Boolean approved = true;

    @Builder.Default
    @Column(nullable = false)
    private Boolean flagged = false;

    @Column(length = 500)
    private String flaggedReason;

    // Images
    @ElementCollection
    @Column(length = 500)
    private java.util.List<String> imageUrls;

    // Version for optimistic locking
    @Version
    private Long version;

    // Audit fields
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // Soft delete
    @Builder.Default
    @Column(nullable = false)
    private Boolean deleted = false;

    private LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Business methods
    public void incrementHelpful() {
        this.helpfulCount++;
        this.helpful = true;
    }

    public void addRestaurantResponse(String response) {
        this.restaurantResponse = response;
        this.restaurantRespondedAt = LocalDateTime.now();
    }
}
