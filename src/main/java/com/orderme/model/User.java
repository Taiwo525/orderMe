package com.orderme.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.orderme.dto.RestaurantDto;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Entity
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "users", indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true),
        @Index(name = "idx_user_role", columnList = "userRole"),
        @Index(name = "idx_user_status", columnList = "accountStatus")
})
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Full name is required")
    @Column(nullable = false, length = 200)
    private String fullName;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Email is required")
    @Column(nullable = false, unique = true)
    private String email;

    @JsonIgnore
    @Column(length = 255)
    private String password; // Nullable for OAuth2 users

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private UserRole userRole = UserRole.CUSTOMER;

    // Additional roles for granular permissions
    @Builder.Default
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"), inverseJoinColumns = @JoinColumn(name = "role_id"))
    private List<Role> roles = new ArrayList<>();

    // OAuth2 provider information
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AuthProvider provider; // LOCAL, GOOGLE, FACEBOOK, etc.

    @Column(length = 255)
    private String providerId; // OAuth2 provider's user ID

    @Column(length = 500)
    private String profileImageUrl;

    @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Invalid phone number")
    @Column(length = 20)
    private String phoneNumber;

    @Builder.Default
    @Column(nullable = false)
    private Boolean emailVerified = false;

    private LocalDateTime emailVerifiedAt;

    @Column(length = 100)
    private String emailVerificationToken;

    private LocalDateTime emailVerificationTokenExpiresAt;

    @Builder.Default
    @Column(nullable = false)
    private Boolean phoneVerified = false;

    private LocalDateTime phoneVerifiedAt;

    // Account status
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Builder.Default
    @Column(nullable = false)
    private Boolean accountLocked = false;

    private LocalDateTime lockedAt;

    @Column(length = 500)
    private String lockReason;

    // Password reset
    @JsonIgnore
    @Column(length = 255)
    private String resetPasswordToken;

    private LocalDateTime resetPasswordTokenExpiresAt;

    // Login tracking
    private LocalDateTime lastLoginAt;

    @Column(length = 45)
    private String lastLoginIp;

    @Builder.Default
    @Column(nullable = false)
    private Integer failedLoginAttempts = 0;

    private LocalDateTime lastFailedLoginAt;

    // Relationships
    @Builder.Default
    @JsonIgnore
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "customer")
    private List<Order> orders = new ArrayList<>();

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "user_favorites", joinColumns = @JoinColumn(name = "user_id"))
    private List<RestaurantDto> favorites = new ArrayList<>();

    @Builder.Default
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "user_id")
    private List<Address> addresses = new ArrayList<>();

    @OneToOne(mappedBy = "customer", cascade = CascadeType.ALL)
    private Cart cart;

    // Refresh tokens
    @Builder.Default
    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RefreshToken> refreshTokens = new ArrayList<>();

    // Preferences
    @Column(columnDefinition = "TEXT")
    private String preferences; // JSON format

    // Marketing preferences
    @Builder.Default
    @Column(nullable = false)
    private Boolean marketingEmailsEnabled = true;

    @Builder.Default
    @Column(nullable = false)
    private Boolean pushNotificationsEnabled = true;

    // Version for optimistic locking
    @Version
    private Long version;

    // Audit fields
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column
    private Long createdBy;

    @Column
    private Long updatedBy;

    // Soft delete
    @Builder.Default
    @Column(nullable = false)
    private Boolean deleted = false;

    private LocalDateTime deletedAt;

    @Column
    private Long deletedBy;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // UserDetails implementation
    @Override
    @JsonIgnore
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();

        // Add main role
        authorities.add(new SimpleGrantedAuthority(userRole.name()));

        // Add additional roles
        if (roles != null && !roles.isEmpty()) {
            authorities.addAll(roles.stream()
                    .filter(Role::getActive)
                    .map(role -> new SimpleGrantedAuthority(role.getName()))
                    .collect(Collectors.toList()));
        }

        return authorities;
    }

    @Override
    @JsonIgnore
    public String getUsername() {
        return email;
    }

    @Override
    @JsonIgnore
    public boolean isAccountNonExpired() {
        return !deleted;
    }

    @Override
    @JsonIgnore
    public boolean isAccountNonLocked() {
        return !accountLocked;
    }

    @Override
    @JsonIgnore
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    @JsonIgnore
    public boolean isEnabled() {
        return accountStatus == AccountStatus.ACTIVE && !deleted;
    }

    // Business methods
    public void lockAccount(String reason) {
        this.accountLocked = true;
        this.lockedAt = LocalDateTime.now();
        this.lockReason = reason;
        this.accountStatus = AccountStatus.LOCKED;
    }

    public void unlockAccount() {
        this.accountLocked = false;
        this.lockedAt = null;
        this.lockReason = null;
        this.accountStatus = AccountStatus.ACTIVE;
        this.failedLoginAttempts = 0;
    }

    public void recordSuccessfulLogin(String ipAddress) {
        this.lastLoginAt = LocalDateTime.now();
        this.lastLoginIp = ipAddress;
        this.failedLoginAttempts = 0;
    }

    public void recordFailedLogin() {
        this.failedLoginAttempts++;
        this.lastFailedLoginAt = LocalDateTime.now();

        // Lock account after 5 failed attempts
        if (this.failedLoginAttempts >= 5) {
            lockAccount("Too many failed login attempts");
        }
    }

    public void verifyEmail() {
        this.emailVerified = true;
        this.emailVerifiedAt = LocalDateTime.now();
        this.emailVerificationToken = null;
        this.emailVerificationTokenExpiresAt = null;
    }

    public boolean isOAuth2User() {
        return provider != null && provider != AuthProvider.LOCAL;
    }
}
