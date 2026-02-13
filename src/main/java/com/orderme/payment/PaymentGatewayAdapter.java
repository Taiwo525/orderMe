package com.orderme.payment;

import com.orderme.model.Payment;
import com.orderme.model.PaymentGateway;

import java.math.BigDecimal;

/**
 * Payment gateway interface for Strategy pattern
 * Allows multiple payment gateway implementations
 */
public interface PaymentGatewayAdapter {

    /**
     * Get the gateway type this adapter handles
     */
    PaymentGateway getGatewayType();

    /**
     * Initialize a payment
     * 
     * @return Payment reference/transaction ID from the gateway
     */
    String initiatePayment(Payment payment, String customerEmail, String description);

    /**
     * Verify a payment
     * 
     * @return true if payment is successful
     */
    boolean verifyPayment(String reference);

    /**
     * Get payment status from gateway
     */
    String getPaymentStatus(String reference);

    /**
     * Process refund
     * 
     * @return Refund reference
     */
    String processRefund(String paymentReference, BigDecimal amount, String reason);

    /**
     * Verify webhook signature
     */
    boolean verifyWebhookSignature(String payload, String signature);
}
