package com.pivot.domain.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity @Table(name = "login_attempt") @Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginAttempt {
    @Id @Column(length = 254) private String email;
    private int failures;
    private Instant windowStart;
    private Instant blockedUntil;
    public boolean blocked(Instant now) { return blockedUntil != null && now.isBefore(blockedUntil); }
    public void failed(Instant now) {
        if (windowStart == null || !now.isBefore(windowStart.plusSeconds(900))) { failures = 0; windowStart = now; }
        if (++failures >= 5) blockedUntil = now.plusSeconds(900);
    }
    public void reset() { failures = 0; windowStart = null; blockedUntil = null; }
}
