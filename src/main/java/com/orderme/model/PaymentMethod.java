package com.orderme.model;

/**
 * Payment method enum representing how the payment is made
 */
public enum PaymentMethod {
    /**
     * Credit card payment
     */
    CREDIT_CARD,

    /**
     * Debit card payment
     */
    DEBIT_CARD,

    /**
     * Bank transfer
     */
    BANK_TRANSFER,

    /**
     * USSD code
     */
    USSD,

    /**
     * Mobile money
     */
    MOBILE_MONEY,

    /**
     * Cash on delivery
     */
    CASH_ON_DELIVERY,

    /**
     * Digital wallet
     */
    WALLET,

    /**
     * QR code payment
     */
    QR_CODE,

    /**
     * Bank account
     */
    BANK_ACCOUNT,

    /**
     * Other payment methods
     */
    OTHER
}
