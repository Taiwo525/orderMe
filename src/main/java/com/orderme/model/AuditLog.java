package com.orderme.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Audit log entity for tracking all important operations
 */
@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_user", columnList = "userId"),
        @Index(name = "idx_audit_entity", columnList = "entityType, entityId"),
        @Index(name = "idx_audit_action", columnList = "action"),
        @Index(name = "idx_audit_timestamp", columnList = "timestamp")
})
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User who performed the action
    @Column(name = "userId")
    private Long userId;

    @Column(length = 255)
    private String username;

    // Action performed
    @Column(nullable = false, length = 50)
    private String action; // CREATE, UPDATE, DELETE, LOGIN, LOGOUT, etc.

    // Entity information
    @Column(nullable = false, length = 100)
    private String entityType; // e.g., Order, Payment, User, Restaurant

    @Column(name = "entityId")
    private Long entityId;

    @Column(length = 255)
    private String entityName;

    // Details of the change
    @Column(columnDefinition = "TEXT")
    private String oldValue; // JSON representation of old state

    @Column(columnDefinition = "TEXT")
    private String newValue; // JSON representation of new state

    @Column(columnDefinition = "TEXT")
    private String changes; // Specific fields that changed

    // Request information
    @Column(length = 45)
    private String ipAddress;

    @Column(length = 500)
    private String userAgent;

    @Column(length = 255)
    private String requestUri;

    @Column(length = 10)
    private String httpMethod;

    // Result
    @Builder.Default
    @Column(nullable = false)
    private Boolean success = true;

    @Column(length = 1000)
    private String errorMessage;

    // Additional context
    @Column(columnDefinition = "TEXT")
    private String metadata;

    // Timestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        timestamp = LocalDateTime.now();
    }
}
