package com.orderme.exception;

public class PaymentException extends BusinessException {
    public PaymentException(String message) {
        super(message, "PAYMENT_ERROR");
    }

    public PaymentException(String message, Throwable cause) {
        super(message, cause);
    }
}
