package com.mycompany.automatedparkinglotsystem;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ParkingController {

    private final ParkingService parkingService;
    private final JwtUtil jwtUtil;
    private final boolean cookieSecure;

    public ParkingController(ParkingService parkingService, JwtUtil jwtUtil,
                             @Value("${COOKIE_SECURE:true}") boolean cookieSecure) {
        this.parkingService = parkingService;
        this.jwtUtil = jwtUtil;
        this.cookieSecure = cookieSecure;
    }

    @GetMapping("/entry/status")
    public ResponseEntity<?> getEntryStatus() {
        return ResponseEntity.ok(parkingService.getEntryDashboardStatus());
    }

    @GetMapping("/entry/check-vip")
    public ResponseEntity<?> checkVip(@RequestParam("plate") String plate) {
        return ResponseEntity.ok(Map.of("isVip", parkingService.isHiddenVipPlate(plate)));
    }

    @PostMapping("/entry/park")
    public ResponseEntity<?> parkVehicle(@RequestBody Map<String, String> body) {
        String plate = body.getOrDefault("plateNumber", "");
        String type = body.get("vehicleType");
        return ResponseEntity.ok(parkingService.processEntry(plate, type));
    }

    @PostMapping("/exit/lookup")
    public ResponseEntity<?> lookupExit(@RequestBody Map<String, String> body) {
        String plate = body.getOrDefault("plateNumber", "");
        return ResponseEntity.ok(parkingService.lookupExit(plate));
    }

    @PostMapping("/exit/confirm-paid")
    public ResponseEntity<?> confirmPaid(@RequestBody Map<String, String> body) {
        String plate = body.getOrDefault("plateNumber", "");
        if (plate == null || plate.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please enter a vehicle number."));
        }
        return ResponseEntity.ok(parkingService.confirmExitPayment(plate));
    }

    @GetMapping("/slots")
    public ResponseEntity<?> viewAllSlots() {
        return ResponseEntity.ok(parkingService.getAllSlotsPublicView());
    }

    @GetMapping("/admin/master-report")
    public ResponseEntity<?> getMasterReport() {
        return ResponseEntity.ok(parkingService.getMasterReportsAndMonthlySummary());
    }

    @GetMapping("/admin/live-end-day")
    public ResponseEntity<?> getLiveEndDay() {
        return ResponseEntity.ok(parkingService.getLiveTodayReport());
    }

    @PostMapping("/admin/confirm-end-day")
    public ResponseEntity<?> confirmEndDay() {
        return ResponseEntity.ok(parkingService.closeDayReport());
    }

    @PostMapping("/admin/shutdown")
    public ResponseEntity<?> shutdownSystem(HttpServletRequest request, HttpServletResponse response) {
        String token = JwtAuthFilter.extractToken(request);
        jwtUtil.revokeToken(token);

        Cookie cookie = new Cookie("SPMS_AUTH_TOKEN", "");
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setAttribute("SameSite", "Lax");
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.ok(Map.of("voiceMessage", "Shutting down system. Goodbye!"));
    }
}
