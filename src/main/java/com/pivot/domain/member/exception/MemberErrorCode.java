package com.pivot.domain.member.exception;

import com.pivot.global.exception.ErrorCode;
import org.springframework.http.HttpStatus;
import lombok.Getter;

@Getter
public enum MemberErrorCode implements ErrorCode {
    MEMBER_EMAIL_ALREADY_EXISTS;
    private final HttpStatus status = HttpStatus.CONFLICT;
    private final String message = "이미 가입된 이메일입니다.";
    public String getCode() { return name(); }
}
