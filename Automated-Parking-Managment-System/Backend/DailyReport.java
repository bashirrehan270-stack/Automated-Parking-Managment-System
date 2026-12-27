/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "daily_reports")
public class DailyReport {
    @Id
    private LocalDate reportDate;

    private int totalVehicles;
    private int bikes;
    private int cars;
    private int vipVehicles;
    private int bigVehicles;
    private double totalRevenue;

    public DailyReport() {}

    public DailyReport(LocalDate reportDate, int totalVehicles, int bikes, int cars,
                       int vipVehicles, int bigVehicles, double totalRevenue) {
        this.reportDate = reportDate;
        this.totalVehicles = totalVehicles;
        this.bikes = bikes;
        this.cars = cars;
        this.vipVehicles = vipVehicles;
        this.bigVehicles = bigVehicles;
        this.totalRevenue = totalRevenue;
    }

    public LocalDate getReportDate() { return reportDate; }
    public int getTotalVehicles() { return totalVehicles; }
    public int getBikes() { return bikes; }
    public int getCars() { return cars; }
    public int getVipVehicles() { return vipVehicles; }
    public int getBigVehicles() { return bigVehicles; }
    public double getTotalRevenue() { return totalRevenue; }
}
