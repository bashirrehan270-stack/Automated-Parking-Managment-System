package com.mycompany.automatedparkinglotsystem;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.exceptions.JWTVerificationException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    private static final Set<String> VALID_ROLES =
            Set.of("ENTRY", "EXIT", "ADMIN");

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // Allow CORS preflight requests
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = extractToken(request);

        if (token != null && !token.isBlank()
                && SecurityContextHolder.getContext()
                .getAuthentication() == null) {

            try {
                DecodedJWT claims = jwtUtil.extractAllClaims(token);

                String workerId = claims.getSubject();
                String gate = claims.getClaim("gate").asString();

                if (workerId != null
                        && !workerId.isBlank()
                        && gate != null
                        && VALID_ROLES.contains(gate)) {

                    String gateRole = "ROLE_" + gate;

                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(
                                    workerId,
                                    null,
                                    List.of(
                                        new SimpleGrantedAuthority(gateRole)
                                    )
                            );

                    SecurityContextHolder.getContext()
                            .setAuthentication(auth);
                }

            } catch (JWTVerificationException | IllegalArgumentException
                     | SecurityException ex) {

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    // Extract JWT from Authorization header or HttpOnly cookie
    public static String extractToken(HttpServletRequest request) {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null
                && authHeader.startsWith("Bearer ")) {

            return authHeader.substring(7).trim();
        }

        Cookie[] cookies = request.getCookies();

        if (cookies != null) {

            for (Cookie cookie : cookies) {

                if ("SPMS_AUTH_TOKEN".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        return null;
    }
}