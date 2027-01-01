package com.mycompany.automatedparkinglotsystem;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Base64;
import java.security.SecureRandom;
import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {
    private static String randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
    private final String key = randomKey();
    private final JwtUtil jwt = new JwtUtil(key, 60000);

    @Test void preservesOperatorClaims() {
        for (String gate : new String[]{"ENTRY", "EXIT", "ADMIN"}) {
            var claims = jwt.extractAllClaims(jwt.generateToken("worker", "Demo", gate));
            assertEquals("worker", claims.getSubject());
            assertEquals("Demo", claims.getClaim("fullName").asString());
            assertEquals(gate, claims.getClaim("gate").asString());
            assertEquals("HS256", claims.getAlgorithm());
        }
    }

    @Test void logoutIsIdempotentAndNewLoginWorks() {
        String token = jwt.generateToken("worker", "Demo", "ENTRY");
        jwt.revokeToken(token);
        jwt.revokeToken(token);
        assertThrows(SecurityException.class, () -> jwt.extractAllClaims(token));
        jwt.extractAllClaims(jwt.generateToken("worker", "Demo", "ENTRY"));
    }

    @Test void rejectsDifferentSigner() {
        String token = new JwtUtil(randomKey(), 60000).generateToken("worker", "Demo", "EXIT");
        assertThrows(JWTVerificationException.class, () -> jwt.extractAllClaims(token));
    }

    @Test void rejectsExpiredToken() {
        String token = JWT.create().withJWTId("test").withExpiresAt(Instant.now().minusSeconds(60))
                .sign(Algorithm.HMAC256(Base64.getDecoder().decode(key)));
        assertThrows(TokenExpiredException.class, () -> jwt.extractAllClaims(token));
    }

    @Test void rejectsWrongFormatAndExcessLength() {
        assertThrows(IllegalArgumentException.class, () -> jwt.extractAllClaims("a.b.c.d.e"));
        assertThrows(IllegalArgumentException.class, () -> jwt.extractAllClaims("x".repeat(4097)));
    }

    @Test void rejectsShortKey() {
        assertThrows(IllegalArgumentException.class, () -> new JwtUtil("YWJj", 60000));
    }
}
