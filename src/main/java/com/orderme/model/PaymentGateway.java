package com.orderme.model;

/**
 * Payment gateway enum for multi-gateway support
 */
public enum PaymentGateway {
    /**
     * Stripe payment gateway
     */
    STRIPE,

    /**
     * Paystack payment gateway (popular in Africa)
     */
    PAYSTACK,

    /**
     * Opay payment gateway
     */
    OPAY,

    /**
     * Flutterwave payment gateway
     */
    FLUTTERWAVE,

    /**
     * Manual/Cash payment (offline)
     */
    CASH,

    /**
     * Bank transfer
     */
    BANK_TRANSFER,

    /**
     * USSD payment (Unstructured Supplementary Service Data)
     */
    USSD,

    /**
     * Wallet payment (internal wallet)
     */
    WALLET,

    /**
     * PayPal payment gateway
     */
    PAYPAL,

    /**
     * Other payment methods
     */
    OTHER
}
