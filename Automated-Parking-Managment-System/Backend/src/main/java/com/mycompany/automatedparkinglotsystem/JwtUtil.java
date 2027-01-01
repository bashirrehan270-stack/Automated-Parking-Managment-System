package com.mycompany.automatedparkinglotsystem;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtUtil {
    private final Algorithm algorithm;
    private final JWTVerifier verifier;
    private final long expirationMs;
    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();

    public JwtUtil(@Value("${jwt.secret}") String secretKeyBase64,
                   @Value("${jwt.expiration.ms}") long expirationMs) {
        byte[] key = Base64.getDecoder().decode(secretKeyBase64);
        if (key.length < 32 || expirationMs <= 0) {
            throw new IllegalArgumentException("Invalid JWT signing key length or lifetime");
        }
        this.algorithm = Algorithm.HMAC256(key);
        this.expirationMs = expirationMs;
        this.verifier = JWT.require(algorithm)
                .withClaimPresence("exp")
                .withClaimPresence("jti")
                .build();
    }

    public String generateToken(String workerId, String fullName, String assignedGate) {
        Instant now = Instant.now();
        return JWT.create()
                .withJWTId(UUID.randomUUID().toString())
                .withSubject(workerId)
                .withClaim("fullName", fullName)
                .withClaim("gate", assignedGate)
                .withIssuedAt(now)
                .withExpiresAt(now.plusMillis(expirationMs))
                .sign(algorithm);
    }

    public DecodedJWT extractAllClaims(String token) {
        if (token == null || token.length() > 4096 ||
                token.chars().filter(ch -> ch == '.').count() != 2) {
            throw new IllegalArgumentException("Expected a compact signed token");
        }
        DecodedJWT jwt = verifier.verify(token);
        if (jwt.getId() == null || jwt.getId().isBlank() || jwt.getExpiresAt() == null ||
                jwt.getHeaderClaim("zip").asString() != null || revoked.containsKey(jwt.getId())) {
            throw new SecurityException("Invalid or revoked token");
        }
        return jwt;
    }

    public void revokeToken(String token) {
        if (token == null || token.isBlank()) return;
        try {
            DecodedJWT jwt = extractAllClaims(token);
            revoked.entrySet().removeIf(e -> !e.getValue().isAfter(Instant.now()));
            revoked.put(jwt.getId(), jwt.getExpiresAt().toInstant());
        } catch (com.auth0.jwt.exceptions.JWTVerificationException |
                 IllegalArgumentException | SecurityException ignored) {
            // Invalid, expired or previously revoked tokens cannot grant access.
        }
    }
}
