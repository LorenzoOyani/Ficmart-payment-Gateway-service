package com.org.domain.enums;

import org.springframework.http.HttpStatus;

public enum ErrorCode {


    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Payment Not Found"),
    INVALID_PAYMENT(HttpStatus.BAD_REQUEST, "Invalid Payment Request"),
    DUPLICATE_PAYMENT(HttpStatus.CONFLICT, "Duplicate Payment Reference"),

    WEBHOOK_PROCESSING_FAILED(HttpStatus.UNPROCESSABLE_CONTENT, "Webhook Processing failed"),
    WEBHOOK_EVENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Webhook not found");

    private final HttpStatus httpStatus;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }
}
