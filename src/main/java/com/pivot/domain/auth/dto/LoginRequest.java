package com.pivot.domain.auth.dto;

import jakarta.validation.constraints.*;
import java.util.Locale;

public record LoginRequest(@NotBlank @Email @Size(max=254) String email,
                           @NotBlank @Size(max=100) String password, boolean rememberMe) {
    public LoginRequest { email = email == null ? null : email.strip().toLowerCase(Locale.ROOT); }
    @Override public String toString() { return "LoginRequest[redacted]"; }
}
