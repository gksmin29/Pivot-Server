package com.pivot.domain.auth;

import com.pivot.domain.auth.entity.LoginSession;
import com.pivot.global.jwt.JwtProvider;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.Base64;
import static org.assertj.core.api.Assertions.*;

class AuthPolicyTests {
    private final Instant now = Instant.parse("2026-01-01T00:00:00Z");
    @Test @DisplayName("일반 로그인은 활동 후 정확히 30분에 만료된다")
    void idleExpiry() {
        var session=LoginSession.create(1L,false,now);
        assertThat(session.valid(now.plusSeconds(1799))).isTrue();
        assertThat(session.valid(now.plusSeconds(1800))).isFalse();
        session.touch(now.plusSeconds(600));
        assertThat(session.valid(now.plusSeconds(1800))).isTrue();
        assertThat(session.valid(now.plusSeconds(2400))).isFalse();
    }
    @Test @DisplayName("로그인 유지의 14일 한도는 활동과 무관하며 로그아웃 즉시 무효화된다")
    void absoluteExpiry() {
        var session=LoginSession.create(1L,true,now);
        session.touch(now.plus(Duration.ofDays(13)));
        assertThat(session.valid(now.plus(Duration.ofDays(14)))).isFalse();
        session.revoke();
        assertThat(session.valid(now)).isFalse();
    }
    @Test @DisplayName("JWT 회원과 로그인 식별자를 보존하며 만료와 토큰 용도를 검증한다")
    void jwt() {
        byte[] key=new byte[32]; new java.security.SecureRandom().nextBytes(key);
        String secret=Base64.getEncoder().encodeToString(key);
        var provider=new JwtProvider(secret, Clock.fixed(now,ZoneOffset.UTC));
        String token=provider.issue(1L,"session-fixture","access",now.plusSeconds(900));
        assertThat(provider.parse(token,"access").memberId()).isEqualTo(1L);
        assertThat(provider.parse(token,"access").sessionId()).isEqualTo("session-fixture");
        assertThatThrownBy(() -> provider.parse(token,"refresh")).isInstanceOf(io.jsonwebtoken.JwtException.class);
        var expired=new JwtProvider(secret,Clock.fixed(now.plusSeconds(901),ZoneOffset.UTC));
        assertThatThrownBy(() -> expired.parse(token,"access")).isInstanceOf(io.jsonwebtoken.JwtException.class);
    }
}
