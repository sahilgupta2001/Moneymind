package com.moneymind.auth.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Slf4j
@Component
public class JwtTokenProvider {

    private final SecretKey signingKey;
    private final long expirationMs;
    private final long refreshExpirationMs;

    /** Minimum signing-key length for HS256 (256 bits / 32 bytes), per RFC 7518. */
    private static final int MIN_KEY_BYTES = 32;

    public JwtTokenProvider(JwtProperties props) {
        String secret = props.secret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret is not configured. Set the JWT_SECRET environment variable to a "
                    + "base64-encoded value of at least 32 bytes. The application will not start "
                    + "without it so that tokens are never signed with a known/empty key.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (RuntimeException e) {
            throw new IllegalStateException(
                    "JWT secret (JWT_SECRET) must be valid base64.", e);
        }
        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(
                    "JWT secret (JWT_SECRET) is too weak: decoded to " + keyBytes.length
                    + " bytes but at least " + MIN_KEY_BYTES + " are required for HS256.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = props.expirationMs();
        this.refreshExpirationMs = props.refreshExpirationMs();
    }

    public String generateAccessToken(String subject, int tokenVersion) {
        return buildToken(subject, tokenVersion, expirationMs, "access");
    }

    public String generateRefreshToken(String subject, int tokenVersion) {
        return buildToken(subject, tokenVersion, refreshExpirationMs, "refresh");
    }

    private String buildToken(String subject, int tokenVersion, long ttlMs, String type) {
        Date now = new Date();
        return Jwts.builder()
                .subject(subject)
                .claim("ver", tokenVersion)
                .claim("type", type)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttlMs))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(Claims claims) {
        return "access".equals(claims.get("type", String.class));
    }

    public boolean isRefreshToken(Claims claims) {
        return "refresh".equals(claims.get("type", String.class));
    }

    public int getTokenVersion(Claims claims) {
        return claims.get("ver", Integer.class);
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }
}
