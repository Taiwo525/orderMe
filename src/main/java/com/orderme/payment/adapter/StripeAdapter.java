package com.orderme.payment.adapter;

import com.orderme.exception.PaymentException;
import com.orderme.model.Payment;
import com.orderme.model.PaymentGateway;
import com.orderme.payment.PaymentGatewayAdapter;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;

/**
 * Stripe payment gateway adapter
 */
@Slf4j
@Component
public class StripeAdapter implements PaymentGatewayAdapter {

    @Value("${payment.stripe.api-key}")
    private String apiKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = apiKey;
        log.info("Stripe adapter initialized");
    }

    @Override
    public PaymentGateway getGatewayType() {
        return PaymentGateway.STRIPE;
    }

    @Override
    public String initiatePayment(Payment payment, String customerEmail, String description) {
        try {
            log.info("Initiating Stripe payment for amount: {}", payment.getAmount());

            // Convert to cents (Stripe uses smallest currency unit)
            long amountInCents = payment.getAmount().multiply(BigDecimal.valueOf(100)).longValue();

            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInCents)
                    .setCurrency(payment.getCurrency().toLowerCase())
                    .setDescription(description)
                    .putMetadata("order_id", payment.getOrder().getId().toString())
                    .putMetadata("idempotency_key", payment.getIdempotencyKey())
                    .build();

            PaymentIntent intent = PaymentIntent.create(params);

            log.info("Stripe payment intent created: {}", intent.getId());
            return intent.getId();

        } catch (StripeException e) {
            log.error("Stripe payment initiation failed", e);
            throw new PaymentException("Failed to initiate Stripe payment: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyPayment(String reference) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(reference);
            return "succeeded".equals(intent.getStatus());
        } catch (StripeException e) {
            log.error("Failed to verify Stripe payment: {}", reference, e);
            return false;
        }
    }

    @Override
    public String getPaymentStatus(String reference) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(reference);
            return intent.getStatus();
        } catch (StripeException e) {
            log.error("Failed to get Stripe payment status: {}", reference, e);
            throw new PaymentException("Failed to get payment status from Stripe", e);
        }
    }

    @Override
    public String processRefund(String paymentReference, BigDecimal amount, String reason) {
        try {
            log.info("Processing Stripe refund for payment: {}", paymentReference);

            long amountInCents = amount.multiply(BigDecimal.valueOf(100)).longValue();

            RefundCreateParams params = RefundCreateParams.builder()
                    .setPaymentIntent(paymentReference)
                    .setAmount(amountInCents)
                    .setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER)
                    .putMetadata("reason", reason)
                    .build();

            Refund refund = Refund.create(params);

            log.info("Stripe refund created: {}", refund.getId());
            return refund.getId();

        } catch (StripeException e) {
            log.error("Stripe refund failed", e);
            throw new PaymentException("Failed to process Stripe refund: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        // Implement Stripe webhook signature verification
        // This requires the webhook secret from Stripe dashboard
        log.debug("Verifying Stripe webhook signature");
        return true; // Placeholder
    }
}
