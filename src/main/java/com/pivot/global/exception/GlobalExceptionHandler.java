package com.pivot.global.exception;

import com.pivot.global.response.CustomResponse;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@NullMarked
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Object> handleBusinessException(BusinessException exception) {
        ErrorCode code = exception.getErrorCode();
        return respond(exception, CustomResponse.failure(code.getStatus().value(), code.getCode(), code.getMessage()), new HttpHeaders(), code.getStatus());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception exception) {
        ErrorCode code = CommonErrorCode.INTERNAL_SERVER_ERROR;
        return respond(exception, CustomResponse.failure(code.getStatus().value(), code.getCode(), code.getMessage()), new HttpHeaders(), code.getStatus());
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, @Nullable Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        CommonErrorCode code = switch (status.value()) {
            case 400 -> CommonErrorCode.INVALID_INPUT;
            case 401 -> CommonErrorCode.UNAUTHORIZED;
            case 403 -> CommonErrorCode.FORBIDDEN;
            case 404 -> CommonErrorCode.RESOURCE_NOT_FOUND;
            case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
            case 406 -> CommonErrorCode.NOT_ACCEPTABLE;
            case 409 -> CommonErrorCode.CONFLICT;
            case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> null;
        };
        CustomResponse<Void> response = code == null
                ? CustomResponse.failure(status.value(), status.is5xxServerError() ? "INTERNAL_SERVER_ERROR" : "HTTP_ERROR",
                    status.is5xxServerError() ? "서버 오류가 발생했습니다." : "요청을 처리할 수 없습니다.")
                : CustomResponse.failure(code.getStatus().value(), code.getCode(), code.getMessage());
        return respond(exception, response, headers, status);
    }

    private ResponseEntity<Object> respond(Exception exception, CustomResponse<Void> body,
            HttpHeaders headers, HttpStatusCode status) {
        log.warn("status={} code={} exception={}", status.value(), body.code(), exception.getClass().getSimpleName());
        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.putAll(headers);
        responseHeaders.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        return new ResponseEntity<>(body, responseHeaders, status);
    }
}
