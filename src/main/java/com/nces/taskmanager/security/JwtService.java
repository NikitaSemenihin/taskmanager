package com.nces.taskmanager.security;

import com.nces.taskmanager.model.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtService {

    public static final String ACCESS_TOKEN_TYPE = "access";
    public static final String REFRESH_TOKEN_TYPE = "refresh";

    private final SecretKey secretKey;
    private final long accessExpirationHours;
    private final long refreshExpirationDays;

    public JwtService(
            @Value("${security.jwt.secret:taskmanager-secret-key-taskmanager-secret-key}") String secret,
            @Value("${security.jwt.expiration-hours:24}") long accessExpirationHours,
            @Value("${security.jwt.refresh-expiration-days:7}") long refreshExpirationDays
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationHours = accessExpirationHours;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    public String generateAccessToken(User user) {
        return buildToken(user, ACCESS_TOKEN_TYPE, Instant.now().plus(accessExpirationHours, ChronoUnit.HOURS));
    }

    public String generateRefreshToken(User user) {
        return buildToken(user, REFRESH_TOKEN_TYPE, Instant.now().plus(refreshExpirationDays, ChronoUnit.DAYS));
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    public String extractTokenType(String token) {
        return extractAllClaims(token).get("tokenType", String.class);
    }

    public Instant extractExpiration(String token) {
        return extractAllClaims(token).getExpiration().toInstant();
    }

    public boolean isTokenValid(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isAccessTokenValid(String token, String username) {
        return isTypedTokenValid(token, username, ACCESS_TOKEN_TYPE);
    }

    public boolean isRefreshTokenValid(String token, String username) {
        return isTypedTokenValid(token, username, REFRESH_TOKEN_TYPE);
    }

    private boolean isTypedTokenValid(String token, String username, String expectedType) {
        try {
            Claims claims = extractAllClaims(token);
            return username.equals(claims.getSubject())
                    && expectedType.equals(claims.get("tokenType", String.class))
                    && !claims.getExpiration().before(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private String buildToken(User user, String tokenType, Instant expiresAt) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(user.getUsername())
                .claim("role", user.getRole().name())
                .claim("tokenType", tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
