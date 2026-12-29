package com.pivot.global.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

@Component
public class JwtProvider {
    private final SecretKey key;
    private final Clock clock;
    public JwtProvider(@Value("${jwt.secret}") String secret, Clock clock) {
        this.key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
        this.clock = clock;
    }
    public String issue(long memberId, String sessionId, String type, Instant expiresAt) {
        return Jwts.builder().issuer("pivot").subject(Long.toString(memberId))
                .claim("sid", sessionId).claim("type", type).id(UUID.randomUUID().toString())
                .issuedAt(Date.from(clock.instant())).expiration(Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256).compact();
    }
    public TokenIdentity parse(String token, String type) {
        var jwt = Jwts.parser().verifyWith(key).requireIssuer("pivot").require("type", type)
                .clock(() -> Date.from(clock.instant())).build().parseSignedClaims(token);
        if (!"HS256".equals(jwt.getHeader().getAlgorithm())) throw new IllegalArgumentException("Invalid token");
        var claims = jwt.getPayload();
        if (claims.getExpiration() == null || !claims.getExpiration().toInstant().isAfter(clock.instant()))
            throw new IllegalArgumentException("Invalid token");
        String sid = claims.get("sid", String.class);
        if (sid == null || sid.isBlank()) throw new IllegalArgumentException("Invalid token");
        return new TokenIdentity(Long.parseLong(claims.getSubject()), sid);
    }
    public record TokenIdentity(long memberId, String sessionId) {}
}
