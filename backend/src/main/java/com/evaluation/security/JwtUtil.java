package com.evaluation.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Creates and verifies HS256 JWTs (design decision D10):
 * one access token, 24 h expiry, no refresh token.
 * The token carries the username (subject) and the role (claim).
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expirationMillis;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expiration-hours}") long expirationHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = expirationHours * 3_600_000L;
    }

    /** Builds a signed token for the given user. */
    public String createToken(String username, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMillis))
                // Explicit HS256: without this jjwt would negotiate a stronger
                // HMAC (e.g. HS384) for long secrets, contradicting the docs.
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Parses the token and verifies signature and expiry.
     *
     * @return the claims, or null if the token is missing, expired,
     *         tampered with, or signed with a different key.
     */
    public Claims parseToken(String token) {
        try {
            return Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
        } catch (Exception e) {
            return null;
        }
    }
}
