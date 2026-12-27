/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ParkingService {

    private final ParkingSlotRepository slotRepo;
    private final MovementLogRepository movementRepo;
    private final ReceiptRecordRepository receiptRepo;
    private final DailyReportRepository reportRepo;

    public ParkingService(ParkingSlotRepository slotRepo, MovementLogRepository movementRepo,
                          ReceiptRecordRepository receiptRepo, DailyReportRepository reportRepo) {
        this.slotRepo = slotRepo;
        this.movementRepo = movementRepo;
        this.receiptRepo = receiptRepo;
        this.reportRepo = reportRepo;
    }

    private double getHourlyRate(String category) {
        return switch (category.toUpperCase()) {
            case "BIKE" -> 30.0;
            case "CAR" -> 50.0;
            case "BIG" -> 100.0;
            default -> 0.0;
        };
    }

    private void recordMovement(String plate, String status) {
        LocalDate today = LocalDate.now();
        int nextSerial = (int) movementRepo.countByLogDate(today) + 1;
        movementRepo.save(new MovmentLog(today, nextSerial, plate.toUpperCase(), status));
    }

    // Entry Gate Startup Briefing + Live Status
    public Map<String, Object> getEntryDashboardStatus() {
        long filled = slotRepo.countByOccupiedTrue();
        long left = 10 - filled;
        LocalDate today = LocalDate.now();

        String lastDaySummary = reportRepo.findTopByOrderByReportDateDesc()
                .map(r -> "Last day " + r.getTotalVehicles() + " vehicles used parking, and total bill was " + r.getTotalRevenue() + " Rupees.")
                .orElse("No previous day closed report found yet.");

        List<MovmentLog> recent = movementRepo.findTop3ByLogDateOrderByDailySerialNoDesc(today);

        Map<String, Object> res = new HashMap<>();
        res.put("totalSlots", 10);
        res.put("filledSlots", filled);
        res.put("leftSlots", left);
        res.put("isFull", left == 0);
        res.put("lastDaySummary", lastDaySummary);
        res.put("recentMovements", recent);
        return res;
    }

    // Check if entered plate is a hidden VIP plate
    public boolean isHiddenVipPlate(String plate) {
        return slotRepo.findByHiddenVipPlateIgnoreCase(plate.trim()).isPresent();
    }

    // Process Vehicle Entry
    @Transactional
    public Map<String, Object> processEntry(String rawPlate, String requestedType) {
        String plate = rawPlate.trim().toUpperCase();
        Map<String, Object> res = new HashMap<>();

        if (slotRepo.countByOccupiedTrue() >= 10) {
            res.put("status", "FULL");
            res.put("voiceMessage", "Parking full! No entry allowed.");
            return res;
        }

        if (slotRepo.findByCurrentPlateIgnoreCase(plate).isPresent()) {
            res.put("status", "DUPLICATE");
            res.put("voiceMessage", "Security Alert! Vehicle " + plate + " is already parked inside.");
            return res;
        }

        LocalDateTime now = LocalDateTime.now();
        String timeStr = now.format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
        String dateStr = now.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));

        // 1. Check Hidden VIP Reserved Slot
        Optional<ParkingSlot> vipOpt = slotRepo.findByHiddenVipPlateIgnoreCase(plate);
        if (vipOpt.isPresent()) {
            ParkingSlot vipSlot = vipOpt.get();
            vipSlot.setOccupied(true);
            vipSlot.setCurrentPlate(plate);
            vipSlot.setEntryTime(now);
            slotRepo.save(vipSlot);
            recordMovement(plate, "ENTER");

            res.put("status", "VIP_PARKED");
            res.put("slotNumber", vipSlot.getSlotNumber());
            res.put("voiceMessage", "Welcome Reserved Card Holder! Park your vehicle in Slot " + vipSlot.getSlotNumber() + ". Your entry time is " + timeStr + ".");
            return res;
        }

        // 2. Normal Vehicle Entry
        String category = requestedType.trim().toUpperCase();
        List<ParkingSlot> freeBays = slotRepo.findByCategoryAndOccupiedFalseOrderBySlotNumberAsc(category);
        if (freeBays.isEmpty()) {
            res.put("status", "NO_SLOT");
            res.put("voiceMessage", "Sorry! No " + category + " slot is available right now.");
            return res;
        }

        ParkingSlot assigned = freeBays.get(0);
        assigned.setOccupied(true);
        assigned.setCurrentPlate(plate);
        assigned.setEntryTime(now);
        slotRepo.save(assigned);
        recordMovement(plate, "ENTER");

        res.put("status", "NORMAL_PARKED");
        res.put("slotNumber", assigned.getSlotNumber());
        res.put("category", category);
        res.put("plateNumber", plate);
        res.put("entryDate", dateStr);
        res.put("entryTime", timeStr);
        res.put("voiceMessage", "Welcome! Park your " + category + " in Slot " + assigned.getSlotNumber() + ". Your entry time is " + timeStr + ".");
        return res;
    }

    // Exit Gate Lookup (Step 1 of Exit)
    @Transactional
    public Map<String, Object> lookupExit(String rawPlate) {
        String plate = rawPlate.trim().toUpperCase();
        Map<String, Object> res = new HashMap<>();

        Optional<ParkingSlot> slotOpt = slotRepo.findByCurrentPlateIgnoreCase(plate);
        if (slotOpt.isEmpty()) {
            res.put("status", "NOT_FOUND");
            res.put("voiceMessage", "Vehicle number " + plate + " not found in parking.");
            return res;
        }

        ParkingSlot slot = slotOpt.get();
        LocalDateTime exitTime = LocalDateTime.now();
        long seconds = Duration.between(slot.getEntryTime(), exitTime).getSeconds();
        long mins = Math.max(1, (long) Math.ceil(seconds / 60.0));
        int slabs = Math.max(1, (int) Math.ceil(mins / 60.0));
        String entryStr = slot.getEntryTime().format(DateTimeFormatter.ofPattern("hh:mm:ss a"));

        // VIP Exit — Immediate Free Receipt & Goodbye
        if ("RESERVED".equals(slot.getCategory())) {
            String rcpNo = "RCP-" + (1000 + receiptRepo.count() + 1);
            ReceiptRecord receipt = new ReceiptRecord(rcpNo, slot.getSlotNumber(), plate, "VIP CARD",
                    slot.getEntryTime(), exitTime, mins, 0.0, 0.0, "VIP CARD");
            receiptRepo.save(receipt);
            recordMovement(plate, "OUT");

            slot.setOccupied(false);
            slot.setCurrentPlate(null);
            slot.setEntryTime(null);
            slotRepo.save(slot);

            res.put("status", "VIP_EXITED");
            res.put("receipt", receipt);
            res.put("voiceMessage", "You entered at " + entryStr + " in Reserved Slot " + slot.getSlotNumber() +
                    ". Parked for " + mins + " minutes. Zero charges applied because you hold a Parking Lot Card. Goodbye!");
            return res;
        }

        // Normal Vehicle — Return Bill Details & Ask Payment
        double rate = getHourlyRate(slot.getCategory());
        double totalBill = slabs * rate;

        res.put("status", "PAYMENT_REQUIRED");
        res.put("slotNumber", slot.getSlotNumber());
        res.put("plateNumber", plate);
        res.put("category", slot.getCategory());
        res.put("entryTime", entryStr);
        res.put("durationMinutes", mins);
        res.put("hourlyRate", rate);
        res.put("totalBill", totalBill);
        res.put("voiceMessage", "You entered at " + entryStr + " in Slot " + slot.getSlotNumber() +
                ". Your vehicle stayed parked for " + mins + " minutes. " + rate + " Rupees per hour charged. Your total bill is " + totalBill + " Rupees. Please pay your bill.");
        return res;
    }

    // Confirm Payment & Generate Final Receipt (Step 2 of Exit)
    @Transactional
    public Map<String, Object> confirmExitPayment(String rawPlate) {
        String plate = rawPlate.trim().toUpperCase();
        Map<String, Object> res = new HashMap<>();

        ParkingSlot slot = slotRepo.findByCurrentPlateIgnoreCase(plate)
                .orElseThrow(() -> new RuntimeException("Vehicle not found"));

        LocalDateTime exitTime = LocalDateTime.now();
        long seconds = Duration.between(slot.getEntryTime(), exitTime).getSeconds();
        long mins = Math.max(1, (long) Math.ceil(seconds / 60.0));
        int slabs = Math.max(1, (int) Math.ceil(mins / 60.0));
        double rate = getHourlyRate(slot.getCategory());
        double totalBill = slabs * rate;

        String rcpNo = "RCP-" + (1000 + receiptRepo.count() + 1);
        ReceiptRecord receipt = new ReceiptRecord(rcpNo, slot.getSlotNumber(), plate, slot.getCategory(),
                slot.getEntryTime(), exitTime, mins, rate, totalBill, "PAID");
        receiptRepo.save(receipt);
        recordMovement(plate, "OUT");

        slot.setOccupied(false);
        slot.setCurrentPlate(null);
        slot.setEntryTime(null);
        slotRepo.save(slot);

        res.put("status", "PAID_CONFIRMED");
        res.put("receipt", receipt);
        res.put("voiceMessage", "Thanks for using parking, goodbye!");
        return res;
    }

    // View Slots (Page 4 — Read-Only Data)
    public List<Map<String, Object>> getAllSlotsPublicView() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (ParkingSlot s : slotRepo.findAllByOrderBySlotNumberAsc()) {
            Map<String, Object> map = new HashMap<>();
            map.put("slotNumber", s.getSlotNumber());
            map.put("occupied", s.isOccupied());
            map.put("plateNumber", s.isOccupied() ? s.getCurrentPlate() : "Available");
                        map.put("entryTime", s.getEntryTime()); // Frontend calculates live ticking seconds
            list.add(map);
        }
        return list;
    }

    // Page 6: Live Today-Only Report (Up to Current Second)
    public Map<String, Object> getLiveTodayReport() {
        LocalDate today = LocalDate.now();
        List<ReceiptRecord> todaysReceipts = receiptRepo.findByReceiptDate(today);

        int bikes = 0, cars = 0, vip = 0, big = 0;
        double revenue = 0.0;

        for (ReceiptRecord r : todaysReceipts) {
            revenue += r.getTotalPaid();
            switch (r.getVehicleType().toUpperCase()) {
                case "BIKE" -> bikes++;
                case "CAR" -> cars++;
                case "VIP CARD" -> vip++;
                case "BIG" -> big++;
            }
        }

        int total = todaysReceipts.size();
        String dateStr = today.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));

        Map<String, Object> res = new HashMap<>();
        res.put("date", dateStr);
        res.put("totalVehicles", total);
        res.put("bikes", bikes);
        res.put("cars", cars);
        res.put("vip", vip);
        res.put("bigVehicles", big);
        res.put("totalRevenue", revenue);
        // Page 6 Voice Rule: Sirf Date, Total Vehicles, aur Total Revenue bolega
        res.put("voiceMessage", "Report Date " + dateStr + ". Total vehicles " + total + ". Total revenue " + revenue + " Rupees.");
        return res;
    }

    // Confirm End Day & Save to DailyReport (Page 6 Action)
    @Transactional
    public DailyReport closeDayReport() {
        Map<String, Object> live = getLiveTodayReport();
        DailyReport report = new DailyReport(
                LocalDate.now(),
                (int) live.get("totalVehicles"),
                (int) live.get("bikes"),
                (int) live.get("cars"),
                (int) live.get("vip"),
                (int) live.get("bigVehicles"),
                (double) live.get("totalRevenue")
        );
        return reportRepo.save(report);
    }

    // Page 5: Day-by-Day Master Report + Auto 30-Day Monthly Report
    public Map<String, Object> getMasterReportsAndMonthlySummary() {
        List<DailyReport> allDays = reportRepo.findAllByOrderByReportDateDesc();
        Map<String, Object> res = new HashMap<>();
        res.put("dailyReports", allDays);

        if (allDays.size() >= 30) {
            List<DailyReport> last30 = allDays.subList(0, 30);
            int mVehicles = last30.stream().mapToInt(DailyReport::getTotalVehicles).sum();
            double mRevenue = last30.stream().mapToDouble(DailyReport::getTotalRevenue).sum();
            res.put("monthlyReady", true);
            res.put("monthlyTotalVehicles", mVehicles);
            res.put("monthlyTotalRevenue", mRevenue);
        } else {
            res.put("monthlyReady", false);
            res.put("daysRecorded", allDays.size());
        }
        return res;
    }
}
