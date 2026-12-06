package com.ringpass.security;

import com.ringpass.config.RingPassProperties;
import com.ringpass.model.Role;
import com.ringpass.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/** Emite y valida tokens JWT firmados con HS512. */
@Service
public class JwtService {
    static final int MIN_SECRET_LENGTH = 32;
    private static final String ISSUER = "ringpass";

    private final SecretKey key;
    private final int expirationHours;
    private final Clock clock;

    public JwtService(RingPassProperties props, Clock clock) {
        String secret = props.jwt() == null ? null : props.jwt().secret();
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos " + MIN_SECRET_LENGTH
                    + " caracteres (genera uno con: openssl rand -base64 48)");
        }
        // SHA-512 del secreto: siempre da una llave de 512 bits, la que exige HS512.
        this.key = Keys.hmacShaKeyFor(sha512(secret));
        this.expirationHours = Math.max(1, props.jwt().expirationHours());
        this.clock = clock;
    }

    public record Token(String value, Instant expiresAt) {}

    public Token issue(User user) {
        Instant now = clock.instant();
        Instant exp = now.plus(expirationHours, ChronoUnit.HOURS);
        String jwt = Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .claim("ver", user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(key, Jwts.SIG.HS512)
                .compact();
        return new Token(jwt, exp);
    }

    /** Devuelve el usuario del token si la firma, el emisor y la vigencia son válidos. */
    public Optional<AuthUser> parse(String token) {
        try {
            Claims c = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Integer ver = c.get("ver", Integer.class);
            return Optional.of(new AuthUser(Long.valueOf(c.getSubject()), c.get("email", String.class),
                    Role.valueOf(c.get("role", String.class)), ver == null ? 0 : ver));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static byte[] sha512(String s) {
        try {
            return MessageDigest.getInstance("SHA-512").digest(s.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
