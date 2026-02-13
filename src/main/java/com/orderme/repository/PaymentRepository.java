package com.orderme.repository;

import com.orderme.model.Payment;
import com.orderme.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Payment entity
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Find payment by reference
     */
    Optional<Payment> findByReferenceAndDeletedFalse(String reference);

    /**
     * Find payment by idempotency key
     */
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    /**
     * Find all payments for an order
     */
    List<Payment> findByOrderIdAndDeletedFalse(Long orderId);

    /**
     * Find payments by status
     */
    List<Payment> findByStatusAndDeletedFalse(PaymentStatus status);

    /**
     * Find failed payments that can be retried
     */
    @Query("SELECT p FROM Payment p WHERE p.status = 'FAILED' AND p.retryCount < p.maxRetries AND p.deleted = false")
    List<Payment> findPaymentsForRetry();

    /**
     * Find expired pending payments
     */
    @Query("SELECT p FROM Payment p WHERE p.status = 'PENDING' AND p.expiresAt < :now AND p.deleted = false")
    List<Payment> findExpiredPayments(@Param("now") LocalDateTime now);

    /**
     * Check if payment exists with idempotency key
     */
    boolean existsByIdempotencyKey(String idempotencyKey);
}
