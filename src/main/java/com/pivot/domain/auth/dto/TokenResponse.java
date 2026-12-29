package com.pivot.domain.auth.dto;

import java.time.Instant;
public record TokenResponse(String accessToken, String tokenType, Instant accessTokenExpiresAt) {
    @Override public String toString() { return "TokenResponse[redacted]"; }
}
