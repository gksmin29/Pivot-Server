package com.pivot.domain.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity @Table(name = "login_session") @Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginSession {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false) private Long memberId;
    @Column(nullable = false) private boolean rememberMe;
    @Column(nullable = false) private boolean active;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant lastActivityAt;
    @Column(length = 64) private String refreshHash;
    public static LoginSession create(Long memberId, boolean rememberMe, Instant now) {
        var s = new LoginSession(); s.id = java.util.UUID.randomUUID().toString();
        s.memberId = memberId; s.rememberMe = rememberMe; s.active = true;
        s.createdAt = now; s.lastActivityAt = now; return s;
    }
    public Instant expiresAt() { return rememberMe ? createdAt.plus(Duration.ofDays(14)) : lastActivityAt.plus(Duration.ofMinutes(30)); }
    public boolean valid(Instant now) { return active && now.isBefore(expiresAt()); }
    public void touch(Instant now) { lastActivityAt = now; }
    public void rotate(String hash) { refreshHash = hash; }
    public void revoke() { active = false; refreshHash = null; }
}
