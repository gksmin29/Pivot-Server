package com.pivot.domain.paymentmethod.exception;

import com.pivot.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PaymentMethodErrorCode implements ErrorCode {
    PAYMENT_METHOD_NOT_FOUND(HttpStatus.NOT_FOUND, "결제 수단을 찾을 수 없습니다."),
    PAYMENT_METHOD_ALREADY_EXISTS(HttpStatus.CONFLICT, "같은 이름의 결제 수단이 이미 있습니다.");

    private final HttpStatus status;
    private final String message;

    PaymentMethodErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override public HttpStatus getStatus() { return status; }
    @Override public String getCode() { return name(); }
    @Override public String getMessage() { return message; }
}
