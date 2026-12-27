/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package com.mycompany.automatedparkinglotsystem;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final OperatorRepository operatorRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final JwtAuthFilter jwtAuthFilter;

    public AuthController(OperatorRepository operatorRepo, PasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil, JwtAuthFilter jwtAuthFilter) {
        this.operatorRepo = operatorRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body, HttpServletResponse response) {
        String workerId = body.getOrDefault("workerId", "").trim().toUpperCase();
        String password = body.getOrDefault("password", "").trim();
        String targetGate = body.getOrDefault("targetGate", "").trim().toUpperCase();

        Optional<Operator> opOpt = operatorRepo.findById(workerId);
        if (opOpt.isEmpty() || !passwordEncoder.matches(password, opOpt.get().getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid Worker ID or Password."));
        }

        Operator op = opOpt.get();

        // Cross-Gate Shift Security Rule
        if (!op.getAssignedGate().equals(targetGate)) {
            String correctGate = switch (op.getAssignedGate()) {
                case "ENTRY" -> "Entry Gate";
                case "EXIT" -> "Exit Gate";
                default -> "Admin Panel";
            };
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Access Denied: Aap ki duty " + correctGate + " par assign hai. " + correctGate + " page par ja kar login karein."));
        }

        String token = jwtUtil.generateToken(op.getWorkerId(), op.getFullName(), op.getAssignedGate());

        // Set Secure HttpOnly Cookie (8-hour shift)
        Cookie cookie = new Cookie("SPMS_AUTH_TOKEN", token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(8 * 60 * 60);
        response.addCookie(cookie);

        return ResponseEntity.ok(Map.of(
                "workerId", op.getWorkerId(),
                "fullName", op.getFullName(),
                "assignedGate", op.getAssignedGate()
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        String token = jwtAuthFilter.extractTokenFromCookie(request);
        jwtUtil.revokeToken(token);

        Cookie cookie = new Cookie("SPMS_AUTH_TOKEN", "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.ok(Map.of("message", "Logged out securely."));
    }
}
