package com.orderme.exception;

public class InvalidRequestException extends BusinessException {
    public InvalidRequestException(String message) {
        super(message, "INVALID_REQUEST");
    }
}
