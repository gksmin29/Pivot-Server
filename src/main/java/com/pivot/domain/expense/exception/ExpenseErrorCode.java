package com.pivot.domain.expense.exception;

import com.pivot.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum ExpenseErrorCode implements ErrorCode {
    EXPENSE_NOT_FOUND(HttpStatus.NOT_FOUND, "소비 기록을 찾을 수 없습니다."),
    CATEGORY_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "사용할 수 없는 카테고리입니다."),
    PAYMENT_METHOD_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "사용할 수 없는 결제 수단입니다."),
    FUTURE_EXPENSE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "미래 소비 일시는 등록할 수 없습니다."),
    CLOSED_MONTH_READ_ONLY(HttpStatus.BAD_REQUEST, "종료 월의 소비 기록은 등록할 수 없습니다."),
    INVALID_CURSOR(HttpStatus.BAD_REQUEST, "페이지 커서가 올바르지 않습니다."),
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "조회 시작일은 종료일보다 늦을 수 없습니다.");

    private final HttpStatus status;
    private final String message;

    ExpenseErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override public HttpStatus getStatus() { return status; }
    @Override public String getCode() { return name(); }
    @Override public String getMessage() { return message; }
}
