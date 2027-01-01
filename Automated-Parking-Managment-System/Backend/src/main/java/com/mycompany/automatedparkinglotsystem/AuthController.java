package com.mycompany.automatedparkinglotsystem;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final OperatorRepository operatorRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${jwt.expiration.ms}")
    private long expirationMs;

    @Value("${COOKIE_SECURE:true}")
    private boolean cookieSecure;

    public AuthController(
            OperatorRepository operatorRepo,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil) {

        this.operatorRepo = operatorRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // Operator login
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> body,
            HttpServletResponse response) {

        String workerId = Optional.ofNullable(
                body.get("workerId"))
                .orElse("")
                .trim()
                .toUpperCase(Locale.ROOT);

        String password = Optional.ofNullable(
                body.get("password"))
                .orElse("");

        String targetGate = Optional.ofNullable(
                body.get("targetGate"))
                .orElse("")
                .trim()
                .toUpperCase(Locale.ROOT);

        // Validate input
        if (workerId.isBlank()
                || password.isBlank()
                || targetGate.isBlank()) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "message",
                            "Worker ID, Password and Gate are required."
                    ));
        }

        // Find operator
        Optional<Operator> opOpt =
                operatorRepo.findById(workerId);

        if (opOpt.isEmpty()
                || !passwordEncoder.matches(
                        password,
                        opOpt.get().getPasswordHash())) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid Worker ID or Password."
                    ));
        }

        Operator op = opOpt.get();

        // Cross-gate access restriction
        if (!op.getAssignedGate().equals(targetGate)) {

            String correctGate = switch (op.getAssignedGate()) {
                case "ENTRY" -> "Entry Gate";
                case "EXIT" -> "Exit Gate";
                case "ADMIN" -> "Admin Panel";
                default -> "Assigned Gate";
            };

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message",
                            "Access Denied: Aap ki duty "
                            + correctGate
                            + " par assign hai. "
                            + correctGate
                            + " page par ja kar login karein."
                    ));
        }

        // Generate JWT
        String token = jwtUtil.generateToken(
                op.getWorkerId(),
                op.getFullName(),
                op.getAssignedGate()
        );

        // Store JWT in HttpOnly cookie
        Cookie cookie = createAuthCookie(
                token,
                Math.toIntExact(expirationMs / 1000)
        );

        response.addCookie(cookie);

        // Return operator information
        return ResponseEntity.ok(Map.of(
                "workerId", op.getWorkerId(),
                "fullName", op.getFullName(),
                "assignedGate", op.getAssignedGate()
        ));
    }

    // Operator logout
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        String token = JwtAuthFilter.extractToken(request);

        if (token != null && !token.isBlank()) {
            jwtUtil.revokeToken(token);
        }

        // Remove authentication cookie
        response.addCookie(createAuthCookie("", 0));

        return ResponseEntity.ok(Map.of(
                "message",
                "Logged out securely."
        ));
    }

    // Authentication cookie configuration
    private Cookie createAuthCookie(
            String token,
            int maxAge) {

        Cookie cookie = new Cookie(
                "SPMS_AUTH_TOKEN",
                token
        );

        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setAttribute("SameSite", "Lax");
        cookie.setPath("/");
        cookie.setMaxAge(maxAge);

        return cookie;
    }
}