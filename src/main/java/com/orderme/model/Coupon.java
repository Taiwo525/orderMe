package com.orderme.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Coupon entity for discount and promotional codes
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "coupons", indexes = {
        @Index(name = "idx_coupon_code", columnList = "code", unique = true),
        @Index(name = "idx_coupon_valid", columnList = "validFrom, validUntil"),
        @Index(name = "idx_coupon_active", columnList = "active")
})
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Coupon code is required")
    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CouponType type; // PERCENTAGE, FIXED_AMOUNT, FREE_DELIVERY

    // Discount value (percentage or fixed amount)
    @Positive(message = "Discount value must be positive")
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal discountValue;

    // Minimum order amount to apply coupon
    @Column(precision = 19, scale = 4)
    private BigDecimal minimumOrderAmount;

    // Maximum discount amount (for percentage coupons)
    @Column(precision = 19, scale = 4)
    private BigDecimal maximumDiscountAmount;

    // Validity period
    @Column(nullable = false)
    private LocalDateTime validFrom;

    @Future(message = "Valid until date must be in the future")
    @Column(nullable = false)
    private LocalDateTime validUntil;

    // Usage limits
    @Column
    private Integer maxTotalUsage; // Null means unlimited

    @Column
    private Integer maxUsagePerUser; // Null means unlimited

    @Builder.Default
    @Column(nullable = false)
    private Integer currentUsageCount = 0;

    // Applicability
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CouponApplicability applicability; // ALL, SPECIFIC_RESTAURANT, FIRST_ORDER

    // Specific restaurant (if applicability is SPECIFIC_RESTAURANT)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    // Status
    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    // First order only
    @Builder.Default
    @Column(nullable = false)
    private Boolean firstOrderOnly = false;

    // Target user segment
    @Column(length = 50)
    private String targetUserSegment; // NEW_USERS, VIP, ALL

    // Created by
    @Column
    private Long createdBy;

    @Column(length = 200)
    private String createdByName;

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
    public boolean isValid() {
        LocalDateTime now = LocalDateTime.now();
        return active
                && !deleted
                && now.isAfter(validFrom)
                && now.isBefore(validUntil)
                && (maxTotalUsage == null || currentUsageCount < maxTotalUsage);
    }

    public boolean canBeUsedBy(User user, BigDecimal orderAmount, boolean isFirstOrder) {
        if (!isValid()) {
            return false;
        }

        if (firstOrderOnly && !isFirstOrder) {
            return false;
        }

        if (minimumOrderAmount != null && orderAmount.compareTo(minimumOrderAmount) < 0) {
            return false;
        }

        return true;
    }

    public BigDecimal calculateDiscount(BigDecimal orderAmount) {
        if (type == CouponType.PERCENTAGE) {
            BigDecimal discount = orderAmount.multiply(discountValue).divide(BigDecimal.valueOf(100), 2,
                    java.math.RoundingMode.HALF_UP);
            if (maximumDiscountAmount != null && discount.compareTo(maximumDiscountAmount) > 0) {
                return maximumDiscountAmount;
            }
            return discount;
        } else if (type == CouponType.FIXED_AMOUNT) {
            return discountValue.min(orderAmount);
        }
        return BigDecimal.ZERO;
    }

    public void incrementUsage() {
        this.currentUsageCount++;
    }
}
