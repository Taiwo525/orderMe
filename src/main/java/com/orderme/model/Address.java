package com.orderme.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "addresses", indexes = {
        @Index(name = "idx_postal_code", columnList = "postalCode"),
        @Index(name = "idx_city_state", columnList = "city, state")
})
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Street address is required")
    @Column(nullable = false)
    private String streetAddress;

    private String apartmentNumber;

    @NotBlank(message = "City is required")
    @Column(nullable = false)
    private String city;

    @NotBlank(message = "State/Province is required")
    @Column(nullable = false)
    private String state;

    @NotBlank(message = "Country is required")
    @Column(nullable = false, length = 100)
    private String country;

    @NotBlank(message = "Postal code is required")
    @Pattern(regexp = "^[0-9]{5,10}$", message = "Invalid postal code format")
    @Column(nullable = false, length = 10)
    private String postalCode;

    // GPS Coordinates for delivery tracking
    @Column
    private Double latitude;

    @Column
    private Double longitude;

    // Additional delivery instructions
    @Column(length = 500)
    private String deliveryInstructions;

    // Address label (e.g., "Home", "Office", "Other")
    @Column(length = 50)
    private String label;

    // Is this the default address
    @Column(nullable = false)
    private Boolean isDefault = false;

    // Audit fields
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Returns formatted address for display
     */
    public String getFormattedAddress() {
        StringBuilder sb = new StringBuilder();
        sb.append(streetAddress);
        if (apartmentNumber != null && !apartmentNumber.isEmpty()) {
            sb.append(", ").append(apartmentNumber);
        }
        sb.append(", ").append(city);
        sb.append(", ").append(state);
        sb.append(" ").append(postalCode);
        sb.append(", ").append(country);
        return sb.toString();
    }
}
