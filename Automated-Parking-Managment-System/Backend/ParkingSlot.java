/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "parking_slots")
public class ParkingSlot {
    @Id
    private int slotNumber; // 1 to 10

    @Column(nullable = false)
    private String category; // "RESERVED", "BIKE", "CAR", "BIG"

    private String hiddenVipPlate; // Only for RESERVED slots (never shown publicly)
    private boolean occupied;
    private String currentPlate;
    private LocalDateTime entryTime;

    public ParkingSlot() {}

    public ParkingSlot(int slotNumber, String category, String hiddenVipPlate) {
        this.slotNumber = slotNumber;
        this.category = category;
        this.hiddenVipPlate = hiddenVipPlate;
        this.occupied = false;
    }

    public int getSlotNumber() { return slotNumber; }
    public String getCategory() { return category; }
    public String getHiddenVipPlate() { return hiddenVipPlate; }
    public boolean isOccupied() { return occupied; }
    public void setOccupied(boolean occupied) { this.occupied = occupied; }
    public String getCurrentPlate() { return currentPlate; }
    public void setCurrentPlate(String currentPlate) { this.currentPlate = currentPlate; }
    public LocalDateTime getEntryTime() { return entryTime; }
    public void setEntryTime(LocalDateTime entryTime) { this.entryTime = entryTime; }
}
