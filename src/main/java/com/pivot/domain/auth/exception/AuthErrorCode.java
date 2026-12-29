package com.pivot.domain.auth.exception;

import com.pivot.global.exception.ErrorCode;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum AuthErrorCode implements ErrorCode {
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호를 확인해 주세요."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않거나 만료된 인증입니다."),
    LOGIN_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "잠시 후 다시 로그인해 주세요.");
    private final HttpStatus status;
    private final String message;
    AuthErrorCode(HttpStatus status, String message) { this.status = status; this.message = message; }
    public String getCode() { return name(); }
}
