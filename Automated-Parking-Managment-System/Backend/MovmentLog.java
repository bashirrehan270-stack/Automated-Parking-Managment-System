/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "movment_logs")
public class MovmentLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate logDate;
    private int dailySerialNo;
    private String plateNumber;
    private String status; // "ENTER" or "OUT"
    private LocalDateTime timestamp;

    public MovmentLog() {}

    public MovmentLog(LocalDate logDate, int dailySerialNo, String plateNumber, String status) {
        this.logDate = logDate;
        this.dailySerialNo = dailySerialNo;
        this.plateNumber = plateNumber;
        this.status = status;
        this.timestamp = LocalDateTime.now();
    }

    public int getDailySerialNo() { return dailySerialNo; }
    public String getPlateNumber() { return plateNumber; }
    public String getStatus() { return status; }
}
