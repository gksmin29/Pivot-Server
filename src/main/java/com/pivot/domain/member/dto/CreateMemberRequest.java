package com.pivot.domain.member.dto;

import jakarta.validation.constraints.*;
import java.util.Locale;

public record CreateMemberRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9])[!-~]{8,15}$") String password,
        @NotBlank @Pattern(regexp = "[가-힣A-Za-z0-9_]{2,20}") String nickname) {
    public CreateMemberRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
        nickname = nickname == null ? null : nickname.strip();
    }
    @Override
    public String toString() { return "CreateMemberRequest[redacted]"; }
}
