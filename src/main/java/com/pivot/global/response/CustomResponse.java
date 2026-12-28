package com.pivot.global.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record CustomResponse<T>(int status, String code, String message, T data) {
    public static <T> CustomResponse<T> success(T data) {
        return new CustomResponse<>(200, "SUCCESS", "요청이 성공했습니다.", data);
    }

    public static <T> CustomResponse<T> created(T data) {
        return new CustomResponse<>(201, "SUCCESS", "요청이 성공했습니다.", data);
    }

    public static CustomResponse<Void> failure(int status, String code, String message) {
        return new CustomResponse<>(status, code, message, null);
    }
}
