package com.pivot.domain.auth.service;

import com.pivot.domain.auth.dto.*;
import com.pivot.domain.auth.entity.LoginSession;
import com.pivot.domain.auth.repository.*;
import com.pivot.domain.auth.exception.AuthErrorCode;
import com.pivot.domain.member.repository.MemberRepository;
import com.pivot.global.exception.BusinessException;
import com.pivot.global.jwt.JwtProvider;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import java.time.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
@Slf4j
public class AuthService {
    private final MemberRepository members;
    private final LoginSessionRepository sessions;
    private final LoginAttemptRepository attempts;
    private final PasswordEncoder passwords;
    private final JwtProvider jwt;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final String dummyHash;
    public AuthService(MemberRepository members, LoginSessionRepository sessions, LoginAttemptRepository attempts,
            PasswordEncoder passwords, JwtProvider jwt, Clock clock, PlatformTransactionManager manager) {
        this.members=members; this.sessions=sessions; this.attempts=attempts; this.passwords=passwords;
        this.jwt=jwt; this.clock=clock; this.tx=new TransactionTemplate(manager);
        this.dummyHash=passwords.encode(java.util.UUID.randomUUID().toString());
    }
    public IssuedTokens login(LoginRequest request) {
        LoginResult result = tx.execute(status -> {
            Instant now=clock.instant();
            attempts.ensureExists(request.email());
            var attempt=attempts.findLocked(request.email());
            if (attempt.blocked(now)) return new LoginResult(null, null, AuthErrorCode.LOGIN_RATE_LIMITED);
            var member=members.findByEmail(request.email());
            boolean matches=passwords.matches(request.password(), member.map(m -> m.getPasswordHash()).orElse(dummyHash));
            if (member.isEmpty() || !matches) {
                attempt.failed(now);
                return new LoginResult(null, null, AuthErrorCode.INVALID_CREDENTIALS);
            }
            attempt.reset();
            var session=LoginSession.create(member.get().getId(), request.rememberMe(), now);
            var tokens=issue(session);
            sessions.save(session);
            return new LoginResult(tokens, member.get().getId(), null);
        });
        if (result.error()!=null) {
            log.warn("[AuthService]: 로그인 실패 reason={}", result.error().getCode());
            throw new BusinessException(result.error());
        }
        log.info("[AuthService]: 로그인 성공 memberId={}", result.memberId());
        return result.tokens();
    }
    public IssuedTokens refresh(String token) {
        try {
            var identity=parse(token, "refresh");
            IssuedTokens tokens = tx.execute(status -> {
                var session=checked(identity);
                if (!hash(token).equals(session.getRefreshHash())) throw invalid();
                return issue(session);
            });
            log.info("[AuthService]: 토큰 재발급 성공 memberId={}", identity.memberId());
            return tokens;
        } catch (BusinessException exception) {
            log.warn("[AuthService]: 토큰 재발급 실패 reason={}", exception.getErrorCode().getCode());
            throw exception;
        }
    }
    public void logout(String token) {
        if (token==null || token.isBlank()) {
            log.info("[AuthService]: 로그아웃 완료 reason=no_refresh_token");
            return;
        }
        JwtProvider.TokenIdentity identity;
        try {
            identity=jwt.parse(token, "refresh");
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            log.info("[AuthService]: 로그아웃 완료 reason=invalid_or_expired_refresh_token");
            return;
        }
        boolean revoked = Boolean.TRUE.equals(tx.execute(status -> sessions.findLocked(identity.sessionId()).map(session -> {
            if (session.getMemberId()==identity.memberId() && hash(token).equals(session.getRefreshHash())) {
                session.revoke();
                return true;
            }
            return false;
        }).orElse(false)));
        if (revoked) {
            log.info("[AuthService]: 로그아웃 성공 memberId={}", identity.memberId());
        } else {
            log.info("[AuthService]: 로그아웃 완료 memberId={} reason=session_not_active", identity.memberId());
        }
    }
    public AuthenticatedMember authenticate(String token) {
        try {
            var identity=parse(token, "access");
            return tx.execute(status -> {
                var session=checked(identity);
                var member=members.findById(identity.memberId()).orElseThrow(AuthService::invalid);
                session.touch(clock.instant());
                return new AuthenticatedMember(member.getId(), session.getId(), member.getRole().name());
            });
        } catch (BusinessException exception) {
            log.warn("[AuthService]: 인증 실패 reason={}", exception.getErrorCode().getCode());
            throw exception;
        }
    }
    private LoginSession checked(JwtProvider.TokenIdentity identity) {
        var session=sessions.findLocked(identity.sessionId()).orElseThrow(AuthService::invalid);
        if (session.getMemberId()!=identity.memberId() || !session.valid(clock.instant()) || !members.existsById(identity.memberId())) throw invalid();
        return session;
    }
    private JwtProvider.TokenIdentity parse(String token, String type) {
        try { return jwt.parse(token, type); }
        catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) { throw invalid(); }
    }
    private IssuedTokens issue(LoginSession session) {
        Instant now=clock.instant();
        Instant accessExpiry=now.plusSeconds(900);
        if (session.isRememberMe() && session.expiresAt().isBefore(accessExpiry)) accessExpiry=session.expiresAt();
        // Ordinary sessions have a sliding idle limit in DB; refresh JWT must not impose an earlier fixed idle expiry.
        Instant refreshExpiry=session.isRememberMe() ? session.expiresAt() : now.plus(Duration.ofDays(14));
        String refresh=jwt.issue(session.getMemberId(), session.getId(), "refresh", refreshExpiry);
        session.rotate(hash(refresh));
        return new IssuedTokens(new TokenResponse(jwt.issue(session.getMemberId(), session.getId(), "access", accessExpiry),
                "Bearer", accessExpiry), refresh, session.isRememberMe(), session.expiresAt());
    }
    static String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private static BusinessException invalid() { return new BusinessException(AuthErrorCode.INVALID_TOKEN); }
    private record LoginResult(IssuedTokens tokens, Long memberId, AuthErrorCode error) {}
    public record IssuedTokens(TokenResponse response, String refreshToken, boolean rememberMe, Instant sessionExpiresAt) {
        @Override public String toString() { return "IssuedTokens[redacted]"; }
    }
    public record AuthenticatedMember(Long memberId, String sessionId, String role) {}
}
