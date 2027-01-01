package com.mycompany.automatedparkinglotsystem;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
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

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
    }

    private static long billableMinutes(LocalDateTime entry, LocalDateTime exit) {
        Duration elapsed = Duration.between(entry, exit);
        long minutes = elapsed.toMinutes();
        return Math.max(1L, elapsed.minusMinutes(minutes).isPositive() ? minutes + 1 : minutes);
    }

    private double getHourlyRate(String category) {
        return switch (category.toUpperCase(Locale.ROOT)) {
            case "BIKE" -> 30.0;
            case "CAR" -> 50.0;
            case "BIG" -> 100.0;
            default -> 0.0;
        };
    }

    private void recordMovement(String plate, String status) {
        LocalDate today = LocalDate.now();
        int nextSerial = (int) movementRepo.countByLogDate(today) + 1;
        movementRepo.save(new MovmentLog(today, nextSerial, plate.toUpperCase(Locale.ROOT), status));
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
        return !normalize(plate).isEmpty() && slotRepo.findByHiddenVipPlateIgnoreCase(normalize(plate)).isPresent();
    }

    // Process Vehicle Entry
    @Transactional
    public Map<String, Object> processEntry(String rawPlate, String requestedType) {
        String plate = normalize(rawPlate);
        if (plate.isEmpty()) {
            return Map.of("status", "INVALID_PLATE", "voiceMessage", "Please enter a vehicle number.");
        }
        Map<String, Object> res = new HashMap<>();

        if (slotRepo.findByCurrentPlateIgnoreCase(plate).isPresent()) {
            res.put("status", "DUPLICATE");
            res.put("voiceMessage", "Security Alert! Vehicle " + plate + " is already parked inside.");
            return res;
        }

        if (slotRepo.countByOccupiedTrue() >= 10) {
            res.put("status", "FULL");
            res.put("voiceMessage", "Parking full! No entry allowed.");
            return res;
        }

        LocalDateTime now = LocalDateTime.now();
        String timeStr = now.format(DateTimeFormatter.ofPattern("hh:mm:ss a"));
        String dateStr = now.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));

        // 1. Check Hidden VIP Reserved Slot
        Optional<ParkingSlot> vipOpt = slotRepo.findByHiddenVipPlateIgnoreCase(plate);
        if (vipOpt.isPresent()) {
            ParkingSlot vipSlot = vipOpt.get();
            if (vipSlot.isOccupied()) {
                return Map.of("status", "NO_SLOT", "voiceMessage", "Reserved slot is occupied.");
            }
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
        String category = normalize(requestedType);
        if (!Set.of("BIKE", "CAR", "BIG").contains(category)) {
            return Map.of("status", "INVALID_TYPE", "voiceMessage", "Please select Bike, Car or Big.");
        }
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
        String plate = normalize(rawPlate);
        if (plate.isEmpty()) {
            return Map.of("status", "INVALID_PLATE", "voiceMessage", "Please enter a vehicle number.");
        }
        Map<String, Object> res = new HashMap<>();

        Optional<ParkingSlot> slotOpt = slotRepo.findByCurrentPlateIgnoreCase(plate);
        if (slotOpt.isEmpty()) {
            res.put("status", "NOT_FOUND");
            res.put("voiceMessage", "Vehicle number " + plate + " not found in parking.");
            return res;
        }

        ParkingSlot slot = slotOpt.get();
        LocalDateTime exitTime = LocalDateTime.now();
        long mins = billableMinutes(slot.getEntryTime(), exitTime);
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
        String plate = normalize(rawPlate);
        if (plate.isEmpty()) {
            return Map.of("status", "INVALID_PLATE", "voiceMessage", "Please enter a vehicle number.");
        }
        Map<String, Object> res = new HashMap<>();

        ParkingSlot slot = slotRepo.findByCurrentPlateIgnoreCase(plate)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Vehicle not found"));
        if ("RESERVED".equals(slot.getCategory())) {
            return lookupExit(plate);
        }

        LocalDateTime exitTime = LocalDateTime.now();
        long mins = billableMinutes(slot.getEntryTime(), exitTime);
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
            map.put("entryTime",
                s.getEntryTime() == null
                       ? null
                       : s.getEntryTime()
                           .atZone(java.time.ZoneId.systemDefault())
                           .toInstant()
                           .toString()
        );
            list.add(map);
        }
        return list;
    }

    // Page 6: Live Today-Only Report (Up to Current Second)
    public Map<String, Object> getLiveTodayReport() {
        return reportForDate(LocalDate.now());
    }

    private Map<String, Object> reportForDate(LocalDate today) {
        List<ReceiptRecord> todaysReceipts = receiptRepo.findByReceiptDate(today);

        int bikes = 0, cars = 0, vip = 0, big = 0;
        double revenue = 0.0;

        for (ReceiptRecord r : todaysReceipts) {
            revenue += r.getTotalPaid();
            switch (r.getVehicleType().toUpperCase(Locale.ROOT)) {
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
        LocalDate today = LocalDate.now();
        Map<String, Object> live = reportForDate(today);
        DailyReport report = new DailyReport(
                today,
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
