package com.orderme.service;

import com.orderme.dto.InitiatePaymentRequest;
import com.orderme.dto.PaymentResponse;
import com.orderme.exception.IdempotencyException;
import com.orderme.exception.InvalidRequestException;
import com.orderme.exception.PaymentException;
import com.orderme.exception.ResourceNotFoundException;
import com.orderme.model.*;
import com.orderme.payment.PaymentGatewayAdapter;
import com.orderme.payment.PaymentGatewayFactory;
import com.orderme.repository.OrderRepository;
import com.orderme.repository.PaymentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Payment service with idempotency, retry logic, and multi-gateway support
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentGatewayFactory gatewayFactory;
    private final IdempotencyService idempotencyService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Transactional
    @CircuitBreaker(name = "paymentGateway", fallbackMethod = "initiatePaymentFallback")
    @Retry(name = "paymentGateway")
    public PaymentResponse initiatePayment(InitiatePaymentRequest request) {
        log.info("Initiating payment for order: {} with gateway: {}", request.getOrderId(), request.getGateway());

        // Check idempotency - prevent duplicate payment processing
        if (!idempotencyService.isValidIdempotencyKey(request.getIdempotencyKey())) {
            throw new InvalidRequestException("Invalid idempotency key format");
        }

        var existingRecord = idempotencyService.checkIdempotency(request.getIdempotencyKey());
        if (existingRecord.isPresent()) {
            log.warn("Duplicate payment request detected: {}", request.getIdempotencyKey());
            throw new IdempotencyException("Payment already processed with this idempotency key");
        }

        // Get order
        Order order = orderRepository.findByIdAndDeletedFalse(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order", request.getOrderId().toString()));

        // Validate order status
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidRequestException("Order is not in PENDING status");
        }

        // Create payment record
        Payment payment = Payment.builder()
                .order(order)
                .gateway(request.getGateway())
                .method(request.getMethod())
                .amount(BigDecimal.valueOf(order.getTotalPrice()))
                .currency("NGN")
                .status(PaymentStatus.PENDING)
                .reference(generateReference())
                .idempotencyKey(request.getIdempotencyKey())
                .expiresAt(LocalDateTime.now().plusMinutes(15))
                .build();

        payment = paymentRepository.save(payment);

        try {
            // Get gateway adapter and initiate payment
            PaymentGatewayAdapter adapter = gatewayFactory.getAdapter(request.getGateway());
            String gatewayTransactionId = adapter.initiatePayment(
                    payment,
                    order.getCustomer().getEmail(),
                    "Payment for order #" + order.getId());

            payment.setGatewayTransactionId(gatewayTransactionId);
            payment = paymentRepository.save(payment);

            // Record idempotency
            idempotencyService.recordIdempotency(
                    request.getIdempotencyKey(),
                    "/api/v1/payments/initiate",
                    "POST",
                    request.toString(),
                    201,
                    payment.getId().toString(),
                    order.getCustomer().getId());

            // Audit log
            auditService.logPayment("PAYMENT_INITIATED", payment.getId(), 
                    order.getCustomer().getId(), 
                    "Payment initiated: " + payment.getReference());

            log.info("Payment initiated successfully: {}", payment.getReference());

            return buildPaymentResponse(payment);

        } catch (Exception e) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setErrorMessage(e.getMessage());
            paymentRepository.save(payment);

            throw new PaymentException("Failed to initiate payment", e);
        }
    }

    @Transactional
    public PaymentResponse verifyPayment(String reference) {
        log.info("Verifying payment: {}", reference);

        Payment payment = paymentRepository.findByReferenceAndDeletedFalse(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", reference));

        if (payment.getStatus() == PaymentStatus.SUCCESSFUL) {
            log.info("Payment already verified: {}", reference);
            return buildPaymentResponse(payment);
        }

        try {
            PaymentGatewayAdapter adapter = gatewayFactory.getAdapter(payment.getGateway());
            boolean verified = adapter.verifyPayment(payment.getGatewayTransactionId());

            if (verified) {
                payment.setStatus(PaymentStatus.SUCCESSFUL);
                payment.setPaidAt(LocalDateTime.now());

                // Update order status
                Order order = payment.getOrder();
                order.setStatus(OrderStatus.CONFIRMED);
                orderRepository.save(order);

                // Send payment confirmation email
                notificationService.sendPaymentConfirmation(
                        order.getCustomer().getEmail(),
                        payment.getReference(),
                        payment.getAmount() + " " + payment.getCurrency(),
                        order.getCustomer().getFullName());

                // Send order confirmation email
                notificationService.sendOrderConfirmation(
                        order.getCustomer().getEmail(),
                        order.getId(),
                        order.getCustomer().getFullName());

                // Audit log
                auditService.logPayment("PAYMENT_VERIFIED", payment.getId(),
                        order.getCustomer().getId(),
                        "Payment verified successfully: " + reference);

                log.info("Payment verified successfully: {}", reference);
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                
                auditService.logPayment("PAYMENT_VERIFICATION_FAILED", payment.getId(),
                        payment.getOrder().getCustomer().getId(),
                        "Payment verification failed: " + reference);
                
                log.warn("Payment verification failed: {}", reference);
            }

            payment = paymentRepository.save(payment);
            return buildPaymentResponse(payment);

        } catch (Exception e) {
            log.error("Error verifying payment: {}", reference, e);
            throw new PaymentException("Failed to verify payment", e);
        }
    }

    /**
     * Retry failed payments with exponential backoff
     */
    @Async
    @Scheduled(fixedDelay = 300000) // Every 5 minutes
    @Transactional
    public void retryFailedPayments() {
        log.info("Starting retry of failed payments");

        List<Payment> failedPayments = paymentRepository.findPaymentsForRetry();

        for (Payment payment : failedPayments) {
            try {
                payment.incrementRetry();

                PaymentGatewayAdapter adapter = gatewayFactory.getAdapter(payment.getGateway());
                String status = adapter.getPaymentStatus(payment.getGatewayTransactionId());

                if ("succeeded".equalsIgnoreCase(status) || "success".equalsIgnoreCase(status)) {
                    payment.setStatus(PaymentStatus.SUCCESSFUL);
                    payment.setPaidAt(LocalDateTime.now());

                    // Update order
                    Order order = payment.getOrder();
                    order.setStatus(OrderStatus.CONFIRMED);
                    orderRepository.save(order);

                    log.info("Payment retry successful: {}", payment.getReference());
                }

                paymentRepository.save(payment);

            } catch (Exception e) {
                log.error("Failed to retry payment: {}", payment.getReference(), e);
            }
        }

        log.info("Completed retry of failed payments");
    }

    /**
     * Expire old pending payments
     */
    @Scheduled(cron = "0 */15 * * * *") // Every 15 minutes
    @Transactional
    public void expirePendingPayments() {
        log.info("Expiring old pending payments");

        List<Payment> expiredPayments = paymentRepository.findExpiredPayments(LocalDateTime.now());

        for (Payment payment : expiredPayments) {
            payment.setStatus(PaymentStatus.EXPIRED);
            paymentRepository.save(payment);
            log.info("Expired payment: {}", payment.getReference());
        }
    }

    private PaymentResponse buildPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .reference(payment.getReference())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .createdAt(payment.getCreatedAt())
                .expiresAt(payment.getExpiresAt())
                .build();
    }

    private String generateReference() {
        return "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // Fallback method for circuit breaker
    @SuppressWarnings("unused")
    private PaymentResponse initiatePaymentFallback(InitiatePaymentRequest request, Throwable throwable) {
        log.error("Circuit breaker activated for payment initiation", throwable);
        throw new PaymentException("Payment service is currently unavailable. Please try again later.");
    }
}
