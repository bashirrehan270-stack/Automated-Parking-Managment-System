package com.mycompany.automatedparkinglotsystem;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secretKeyBase64;

    @Value("${jwt.expiration.ms}")
    private long expirationMs;

    private final Set<String> revokedTokens =
            ConcurrentHashMap.newKeySet();

    // Generate signing key
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKeyBase64);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // Generate JWT token
    public String generateToken(String workerId,
                                String fullName,
                                String assignedGate) {

        long currentTime = System.currentTimeMillis();

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(workerId)
                .claim("fullName", fullName)
                .claim("gate", assignedGate)
                .issuedAt(new Date(currentTime))
                .expiration(new Date(currentTime + expirationMs))
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    // Validate token and extract claims
    public Claims extractAllClaims(String token) {

        if (revokedTokens.contains(token)) {
            throw new SecurityException(
                    "Token has been revoked on logout."
            );
        }

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Revoke token on logout
    public void revokeToken(String token) {

        if (token != null && !token.isBlank()) {
            revokedTokens.add(token);
        }
    }
}