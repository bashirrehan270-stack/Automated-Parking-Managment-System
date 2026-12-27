/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
//package com.mycompany.automatedparkinglotsystem.model;
package com.mycompany.automatedparkinglotsystem;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "receipt_records")
public class ReceiptRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String receiptNo;
    private LocalDate receiptDate;
    private int slotNumber;
    private String plateNumber;
    private String vehicleType;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private long durationMinutes;
    private double hourlyRate;
    private double totalPaid;
    private String paymentStatus; // "PAID" or "VIP CARD"

    public ReceiptRecord() {}

    public ReceiptRecord(String receiptNo, int slotNumber, String plateNumber, String vehicleType,
                         LocalDateTime entryTime, LocalDateTime exitTime, long durationMinutes,
                         double hourlyRate, double totalPaid, String paymentStatus) {
        this.receiptNo = receiptNo;
        this.receiptDate = LocalDate.now();
        this.slotNumber = slotNumber;
        this.plateNumber = plateNumber;
        this.vehicleType = vehicleType;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.durationMinutes = durationMinutes;
        this.hourlyRate = hourlyRate;
        this.totalPaid = totalPaid;
        this.paymentStatus = paymentStatus;
    }

    public String getReceiptNo() { return receiptNo; }
    public int getSlotNumber() { return slotNumber; }
    public String getPlateNumber() { return plateNumber; }
    public String getVehicleType() { return vehicleType; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public long getDurationMinutes() { return durationMinutes; }
    public double getHourlyRate() { return hourlyRate; }
    public double getTotalPaid() { return totalPaid; }
    public String getPaymentStatus() { return paymentStatus; }
}
