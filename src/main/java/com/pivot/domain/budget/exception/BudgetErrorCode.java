package com.pivot.domain.budget.exception;

import com.pivot.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum BudgetErrorCode implements ErrorCode {
    BUDGET_ALREADY_EXISTS(HttpStatus.CONFLICT, "해당 월 예산이 이미 등록되어 있습니다.");

    private final HttpStatus status;
    private final String message;

    BudgetErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override
    public HttpStatus getStatus() { return status; }

    @Override
    public String getCode() { return name(); }

    @Override
    public String getMessage() { return message; }
}
