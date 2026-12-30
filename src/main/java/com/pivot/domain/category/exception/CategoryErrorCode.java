package com.pivot.domain.category.exception;

import com.pivot.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CategoryErrorCode implements ErrorCode {
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "사용 가능한 카테고리를 찾을 수 없습니다."),
    CATEGORY_PARENT_INVALID(HttpStatus.BAD_REQUEST, "상위 카테고리가 올바르지 않습니다."),
    CATEGORY_ALREADY_EXISTS(HttpStatus.CONFLICT, "같은 이름의 카테고리가 이미 있습니다.");

    private final HttpStatus status;
    private final String message;

    CategoryErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override public HttpStatus getStatus() { return status; }
    @Override public String getCode() { return name(); }
    @Override public String getMessage() { return message; }
}
