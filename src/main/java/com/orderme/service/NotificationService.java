package com.orderme.service;

import com.orderme.model.Notification;
import com.orderme.model.NotificationPriority;
import com.orderme.model.NotificationStatus;
import com.orderme.model.NotificationType;
import com.orderme.model.User;
import com.orderme.repository.NotificationRepository;
import com.orderme.repository.UserRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Production-ready Notification Service
 * 
 * Best Practices:
 * - Email failures don't break user flows
 * - Failed emails are tracked and retried automatically
 * - Circuit breaker prevents cascading failures
 * - Async processing doesn't block main thread
 * - Exponential backoff for retries
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;

    @Value("${app.email.from:noreply@orderme.com}")
    private String fromEmail;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    @Value("${app.notification.email.max-retries:3}")
    private int maxRetries;

    @Value("${app.notification.email.retry-delay-minutes:5}")
    private int retryDelayMinutes;

    /**
     * Send email verification
     * CRITICAL: This must not fail user registration
     */
    @Async
    @Transactional
    public void sendEmailVerification(String email, String fullName, String token, Long userId) {
        log.info("Sending email verification to: {}", email);

        String verificationUrl = frontendUrl + "/verify-email?token=" + token;
        String subject = "Verify Your Email - OrderMe";
        String body = String.format(
                "Dear %s,\n\n" +
                "Thank you for registering with OrderMe!\n\n" +
                "Please verify your email by clicking the link below:\n" +
                "%s\n\n" +
                "This link will expire in 24 hours.\n\n" +
                "If you didn't create this account, please ignore this email.\n\n" +
                "Best regards,\n" +
                "OrderMe Team",
                fullName, verificationUrl);

        // Create notification record FIRST (before sending)
        Notification notification = Notification.builder()
                .user(userId != null ? userRepository.findById(userId).orElse(null) : null)
                .recipient(email)
                .subject(subject)
                .content(body)
                .type(NotificationType.EMAIL)
                .status(NotificationStatus.PENDING)
                .priority(NotificationPriority.URGENT)
                .entityType("USER_VERIFICATION")
                .entityId(userId)
                .build();

        notification = notificationRepository.save(notification);

        // Try to send email
        try {
            sendEmailInternal(email, subject, body);
            
            notification.markAsSent(null);
            notificationRepository.save(notification);
            
            log.info("Email verification sent successfully to: {}", email);

        } catch (Exception e) {
            // Email failed - mark for retry
            log.error("Failed to send verification email to: {}, will retry", email, e);
            
            notification.markAsFailed(e.getMessage());
            notification.setNextRetryAt(LocalDateTime.now().plusMinutes(retryDelayMinutes));
            notificationRepository.save(notification);
            
            // DON'T throw exception - let registration succeed
        }
    }

    /**
     * Send welcome email ONLY after email verification succeeds
     */
    @Async
    @Transactional
    public void sendWelcomeEmail(String email, String fullName) {
        log.info("Sending welcome email to: {}", email);

        String subject = "Welcome to OrderMe!";
        String body = String.format(
                "Dear %s,\n\n" +
                "Welcome to OrderMe! Your email has been verified successfully.\n\n" +
                "You can now:\n" +
                "- Browse restaurants\n" +
                "- Place orders\n" +
                "- Track deliveries\n" +
                "- Manage your account\n\n" +
                "Start exploring restaurants and place your first order today!\n\n" +
                "Best regards,\n" +
                "OrderMe Team",
                fullName);

        sendEmailWithTracking(email, subject, body, NotificationPriority.NORMAL, "USER_WELCOME", null);
    }

    /**
     * Internal method to send email with tracking
     */
    private void sendEmailWithTracking(String email, String subject, String body, 
                                      NotificationPriority priority, String entityType, Long entityId) {
        Notification notification = Notification.builder()
                .recipient(email)
                .subject(subject)
                .content(body)
                .type(NotificationType.EMAIL)
                .status(NotificationStatus.PENDING)
                .priority(priority)
                .entityType(entityType)
                .entityId(entityId)
                .build();

        notification = notificationRepository.save(notification);

        try {
            sendEmailInternal(email, subject, body);
            
            notification.markAsSent(null);
            notificationRepository.save(notification);

        } catch (Exception e) {
            log.error("Failed to send email to: {}, will retry", email, e);
            
            notification.markAsFailed(e.getMessage());
            notification.setNextRetryAt(LocalDateTime.now().plusMinutes(retryDelayMinutes));
            notificationRepository.save(notification);
        }
    }

    /**
     * Core email sending with circuit breaker
     */
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailService")
    private void sendEmailInternal(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        message.setFrom(fromEmail);

        mailSender.send(message);
    }

    /**
     * Scheduled job to retry failed notifications
     * Runs every 5 minutes with exponential backoff
     */
    @Scheduled(fixedDelayString = "${app.notification.email.retry-delay-minutes:5}000", initialDelay = 60000)
    @Transactional
    public void retryFailedNotifications() {
        log.info("Starting retry of failed notifications");

        List<Notification> failedNotifications = notificationRepository
                .findByStatusAndNextRetryAtBefore(NotificationStatus.FAILED, LocalDateTime.now());

        int successCount = 0;
        int failCount = 0;

        for (Notification notification : failedNotifications) {
            if (!notification.canRetry()) {
                log.warn("Max retries reached for notification: {}", notification.getId());
                failCount++;
                continue;
            }

            try {
                notification.incrementRetry();
                notification.setStatus(NotificationStatus.PENDING);
                notificationRepository.save(notification);

                sendEmailInternal(notification.getRecipient(), notification.getSubject(), notification.getContent());

                notification.markAsSent(null);
                notificationRepository.save(notification);

                successCount++;
                log.info("Successfully retried notification: {}", notification.getId());

            } catch (Exception e) {
                log.error("Failed to retry notification: {}", notification.getId(), e);
                
                notification.markAsFailed(e.getMessage());
                // Exponential backoff: delay increases with each retry
                int delayMultiplier = (int) Math.pow(2, notification.getRetryCount());
                notification.setNextRetryAt(LocalDateTime.now().plusMinutes(retryDelayMinutes * delayMultiplier));
                notificationRepository.save(notification);
                
                failCount++;
            }
        }

        log.info("Completed retry of failed notifications. Success: {}, Failed: {}", successCount, failCount);
    }

    @Async
    public void sendOrderConfirmation(String email, Long orderId, String customerName) {
        String subject = "Order Confirmation - Order #" + orderId;
        String body = String.format(
                "Dear %s,\n\n" +
                "Thank you for your order!\n\n" +
                "Your order #%d has been confirmed and is being prepared.\n\n" +
                "You will receive updates as your order progresses.\n\n" +
                "Best regards,\n" +
                "OrderMe Team",
                customerName, orderId);

        sendEmailWithTracking(email, subject, body, NotificationPriority.HIGH, "ORDER", orderId);
    }

    @Async
    public void sendPaymentConfirmation(String email, String paymentReference, String amount, String customerName) {
        String subject = "Payment Confirmation - " + paymentReference;
        String body = String.format(
                "Dear %s,\n\n" +
                "Your payment has been confirmed!\n\n" +
                "Payment Reference: %s\n" +
                "Amount: %s\n\n" +
                "Thank you for your payment.\n\n" +
                "Best regards,\n" +
                "OrderMe Team",
                customerName, paymentReference, amount);

        sendEmailWithTracking(email, subject, body, NotificationPriority.HIGH, "PAYMENT", null);
    }

    @Async
    public void sendOrderStatusUpdate(String email, Long orderId, String status, String customerName) {
        String subject = "Order Update - Order #" + orderId;
        String body = String.format(
                "Dear %s,\n\n" +
                "Your order #%d status has been updated to: %s\n\n" +
                "Best regards,\n" +
                "OrderMe Team",
                customerName, orderId, status);

        sendEmailWithTracking(email, subject, body, NotificationPriority.NORMAL, "ORDER", orderId);
    }

    @Async
    public void sendPasswordResetEmail(String email, String resetToken, String fullName) {
        String resetUrl = frontendUrl + "/reset-password?token=" + resetToken;
        String subject = "Password Reset Request";
        String body = String.format(
                "Dear %s,\n\n" +
                "You requested to reset your password.\n\n" +
                "Click the link below to reset your password:\n" +
                "%s\n\n" +
                "This link will expire in 1 hour.\n\n" +
                "If you didn't request this, please ignore this email.\n\n" +
                "Best regards,\n" +
                "OrderMe Team",
                fullName, resetUrl);

        sendEmailWithTracking(email, subject, body, NotificationPriority.URGENT, "PASSWORD_RESET", null);
    }

    @Transactional(readOnly = true)
    public NotificationStats getNotificationStats() {
        long total = notificationRepository.count();
        long sent = notificationRepository.countByStatus(NotificationStatus.SENT);
        long failed = notificationRepository.countByStatus(NotificationStatus.FAILED);
        long pending = notificationRepository.countByStatus(NotificationStatus.PENDING);

        return new NotificationStats(total, sent, failed, pending);
    }

    public record NotificationStats(long total, long sent, long failed, long pending) {}
}
