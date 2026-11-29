package com.molinex.platform.iam.infrastructure.tokens.jwt;

import java.time.temporal.ChronoUnit;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import com.molinex.platform.iam.interfaces.acl.AuthenticatedPrincipal;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.application.internal.outboundservices.tokens.TokenService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class BearerTokenService implements TokenService {
    private final SecretKey key;
    private final long expirationDays;

    public BearerTokenService(
            @Value("${JWT_SECRET:}")
            String secret,
            @Value("${JWT_EXPIRATION_DAYS:1}")
            long expirationDays) {
        this.key = secret.isBlank() ? null : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        if (expirationDays <= 0) throw new IllegalArgumentException("validation.jwt.expiration.positive");
        this.expirationDays = expirationDays;
    }

    public String issue(AuthenticatedPrincipal principal) {
        if (key == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "JWT signing is unavailable");
        }
        var now = Instant.now();
        return Jwts.builder().subject(principal.subject().toString()).claim("role", principal.role()).claim("millId", principal.millId())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plus(expirationDays, ChronoUnit.DAYS))).signWith(key)
                .compact();
    }

    public Optional<AuthenticatedPrincipal> validate(String token) {
        if (key == null) return Optional.empty();
        try {
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            if (claims.getExpiration() == null || claims.getIssuedAt() == null || claims.getSubject() == null) return Optional.empty();
            var subject = Integer.valueOf(claims.getSubject());
            if (subject <= 0) return Optional.empty();
            var millId = claims.get("millId", Long.class);
            var roleClaim = claims.get("role", String.class);
            if (millId == null) return roleClaim == null ? Optional.of(new AuthenticatedPrincipal(subject, null, null)) : Optional.empty();
            var role = Role.fromValue(roleClaim);
            return Optional.of(new AuthenticatedPrincipal(subject, millId, role.value()));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
