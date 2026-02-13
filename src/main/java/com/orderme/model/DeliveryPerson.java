package com.orderme.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Delivery person entity for managing delivery personnel
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "delivery_persons", indexes = {
        @Index(name = "idx_dp_user", columnList = "user_id", unique = true),
        @Index(name = "idx_dp_status", columnList = "status"),
        @Index(name = "idx_dp_available", columnList = "available")
})
public class DeliveryPerson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotBlank(message = "Full name is required")
    @Column(nullable = false, length = 200)
    private String fullName;

    @Email(message = "Invalid email format")
    @Column(nullable = false, unique = true)
    private String email;

    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Invalid phone number")
    @Column(nullable = false, length = 20)
    private String phoneNumber;

    // Vehicle information
    @Column(length = 50)
    private String vehicleType; // Motorcycle, Bicycle, Car, etc.

    @Column(length = 20)
    private String vehiclePlateNumber;

    @Column(length = 50)
    private String vehicleColor;

    // License information
    @Column(length = 50)
    private String licenseNumber;

    private LocalDateTime licenseExpiryDate;

    // Current status
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryPersonStatus status;

    @Builder.Default
    @Column(nullable = false)
    private Boolean available = false;

    // Current location
    @Column
    private Double currentLatitude;

    @Column
    private Double currentLongitude;

    private LocalDateTime lastLocationUpdate;

    // Performance metrics
    @Builder.Default
    @Column(nullable = false)
    private Integer totalDeliveries = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer successfulDeliveries = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer cancelledDeliveries = 0;

    @Column(precision = 2, scale = 1)
    private BigDecimal averageRating;

    @Builder.Default
    @Column(nullable = false)
    private Integer totalRatings = 0;

    // Active deliveries
    @JsonIgnore
    @OneToMany(mappedBy = "deliveryPerson")
    private List<Delivery> activeDeliveries;

    // Bank information for payments
    @Column(length = 50)
    private String bankName;

    @Column(length = 20)
    private String accountNumber;

    @Column(length = 100)
    private String accountName;

    // Emergency contact
    @Column(length = 200)
    private String emergencyContactName;

    @Column(length = 20)
    private String emergencyContactPhone;

    // Profile image
    @Column(length = 500)
    private String profileImage;

    // Document verification
    @Builder.Default
    @Column(nullable = false)
    private Boolean verified = false;

    private LocalDateTime verifiedAt;

    @Column
    private Long verifiedBy;

    // Onboarding date
    private LocalDateTime onboardedAt;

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
        if (status == null) {
            status = DeliveryPersonStatus.PENDING_VERIFICATION;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Business methods
    public void updateRating(BigDecimal newRating) {
        if (averageRating == null || averageRating.compareTo(BigDecimal.ZERO) == 0) {
            averageRating = newRating;
        } else {
            BigDecimal totalRatingValue = averageRating.multiply(BigDecimal.valueOf(totalRatings));
            averageRating = totalRatingValue.add(newRating).divide(BigDecimal.valueOf(totalRatings + 1), 1,
                    java.math.RoundingMode.HALF_UP);
        }
        totalRatings++;
    }

    public void incrementDeliveries(boolean successful) {
        totalDeliveries++;
        if (successful) {
            successfulDeliveries++;
        } else {
            cancelledDeliveries++;
        }
    }

    public BigDecimal getSuccessRate() {
        if (totalDeliveries == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(successfulDeliveries)
                .divide(BigDecimal.valueOf(totalDeliveries), 2, java.math.RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }
}
