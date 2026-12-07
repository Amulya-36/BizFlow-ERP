package com.tenantflow.security;

import com.tenantflow.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class Tokens {
    private final SecretKey key;

    Tokens(@Value("${app.jwt-secret}") String secret, @Value("${app.demo}") boolean demo) {
        if (secret.isBlank() && !demo) {
            throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes.");
        }
        key = secret.isBlank() ? Jwts.SIG.HS256.key().build()
            : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder().subject(user.getId().toString()).claim("tenantId", user.getTenant().getId())
            .claim("userId", user.getId()).claim("role", user.getRole().name())
            .issuedAt(Date.from(now)).expiration(Date.from(now.plus(Duration.ofHours(8))))
            .signWith(key).compact();
    }

    Claims verify(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
