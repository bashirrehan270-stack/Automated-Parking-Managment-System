/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ParkingController {

    private final ParkingService parkingService;
    private final JwtUtil jwtUtil;
    private final JwtAuthFilter jwtAuthFilter;

    public ParkingController(ParkingService parkingService, JwtUtil jwtUtil, JwtAuthFilter jwtAuthFilter) {
        this.parkingService = parkingService;
        this.jwtUtil = jwtUtil;
        this.jwtAuthFilter = jwtAuthFilter;
    }

    // ================= ENTRY GATE ENDPOINTS =================
    @GetMapping("/entry/status")
    public ResponseEntity<?> getEntryStatus() {
        return ResponseEntity.ok(parkingService.getEntryDashboardStatus());
    }

    @GetMapping("/entry/check-vip")
    public ResponseEntity<?> checkVip(@RequestParam String plate) {
        return ResponseEntity.ok(Map.of("isVip", parkingService.isHiddenVipPlate(plate)));
    }

    @PostMapping("/entry/park")
    public ResponseEntity<?> parkVehicle(@RequestBody Map<String, String> body) {
        String plate = body.getOrDefault("plateNumber", "");
        String type = body.getOrDefault("vehicleType", "CAR");
        return ResponseEntity.ok(parkingService.processEntry(plate, type));
    }

    // ================= EXIT GATE ENDPOINTS =================
    @PostMapping("/exit/lookup")
    public ResponseEntity<?> lookupExit(@RequestBody Map<String, String> body) {
        String plate = body.getOrDefault("plateNumber", "");
        return ResponseEntity.ok(parkingService.lookupExit(plate));
    }

    @PostMapping("/exit/confirm-paid")
    public ResponseEntity<?> confirmPaid(@RequestBody Map<String, String> body) {
        String plate = body.getOrDefault("plateNumber", "");
        return ResponseEntity.ok(parkingService.confirmExitPayment(plate));
    }

    // ================= VIEW SLOTS (ENTRY & EXIT) =================
    @GetMapping("/slots")
    public ResponseEntity<?> viewAllSlots() {
        return ResponseEntity.ok(parkingService.getAllSlotsPublicView());
    }

    // ================= ADMIN PANEL (PAGES 5, 6, 7) =================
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
        String token = jwtAuthFilter.extractTokenFromCookie(request);
        jwtUtil.revokeToken(token);

        Cookie cookie = new Cookie("SPMS_AUTH_TOKEN", "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.ok(Map.of("voiceMessage", "Shutting down system. Goodbye!"));
    }
}
