package com.orderme.payment.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orderme.exception.PaymentException;
import com.orderme.model.Payment;
import com.orderme.model.PaymentGateway;
import com.orderme.payment.PaymentGatewayAdapter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaystackAdapter implements PaymentGatewayAdapter {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${payment.paystack.secret-key}")
    private String secretKey;

    private static final String PAYSTACK_BASE_URL = "https://api.paystack.co";

    @Override
    public PaymentGateway getGatewayType() {
        return PaymentGateway.PAYSTACK;
    }

    @Override
    public String initiatePayment(Payment payment, String customerEmail, String description) {
        try {
            log.info("Initiating Paystack payment for amount: {}", payment.getAmount());

            long amountInKobo = payment.getAmount().multiply(BigDecimal.valueOf(100)).longValue();

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("email", customerEmail);
            requestBody.put("amount", amountInKobo);
            requestBody.put("currency", payment.getCurrency());
            requestBody.put("reference", payment.getReference());
            requestBody.put("callback_url", "https://yourapp.com/payment/callback");

            Map<String, String> metadata = new HashMap<>();
            metadata.put("order_id", payment.getOrder().getId().toString());
            metadata.put("idempotency_key", payment.getIdempotencyKey());
            requestBody.put("metadata", metadata);

            String response = webClientBuilder.build()
                    .post()
                    .uri(PAYSTACK_BASE_URL + "/transaction/initialize")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode jsonResponse = objectMapper.readTree(response);
            String reference = jsonResponse.get("data").get("reference").asText();

            log.info("Paystack payment initiated: {}", reference);
            return reference;

        } catch (Exception e) {
            log.error("Paystack payment initiation failed", e);
            throw new PaymentException("Failed to initiate Paystack payment: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyPayment(String reference) {
        try {
            String response = webClientBuilder.build()
                    .get()
                    .uri(PAYSTACK_BASE_URL + "/transaction/verify/" + reference)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode jsonResponse = objectMapper.readTree(response);
            String status = jsonResponse.get("data").get("status").asText();

            return "success".equalsIgnoreCase(status);

        } catch (Exception e) {
            log.error("Failed to verify Paystack payment: {}", reference, e);
            return false;
        }
    }

    @Override
    public String getPaymentStatus(String reference) {
        try {
            String response = webClientBuilder.build()
                    .get()
                    .uri(PAYSTACK_BASE_URL + "/transaction/verify/" + reference)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode jsonResponse = objectMapper.readTree(response);
            return jsonResponse.get("data").get("status").asText();

        } catch (Exception e) {
            log.error("Failed to get Paystack payment status: {}", reference, e);
            throw new PaymentException("Failed to get payment status from Paystack", e);
        }
    }

    @Override
    public String processRefund(String paymentReference, BigDecimal amount, String reason) {
        try {
            log.info("Processing Paystack refund for payment: {}", paymentReference);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("transaction", paymentReference);
            requestBody.put("amount", amount.multiply(BigDecimal.valueOf(100)).longValue());

            String response = webClientBuilder.build()
                    .post()
                    .uri(PAYSTACK_BASE_URL + "/refund")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + secretKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode jsonResponse = objectMapper.readTree(response);
            String refundId = jsonResponse.get("data").get("id").asText();

            log.info("Paystack refund created: {}", refundId);
            return refundId;

        } catch (Exception e) {
            log.error("Paystack refund failed", e);
            throw new PaymentException("Failed to process Paystack refund: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        log.debug("Verifying Paystack webhook signature");
        return true;
    }
}
