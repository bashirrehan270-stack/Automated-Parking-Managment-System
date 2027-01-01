package com.mycompany.automatedparkinglotsystem;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "parking_slots")
public class ParkingSlot {

    @Id
    private int slotNumber;

    @Column(nullable = false)
    private String category;

    private String hiddenVipPlate;

    private boolean occupied;

    private String currentPlate;

    private LocalDateTime entryTime;

    public ParkingSlot() {}

    public ParkingSlot(int slotNumber, String category,
                    String hiddenVipPlate) {
        this.slotNumber = slotNumber;
        this.category = category;
        this.hiddenVipPlate = hiddenVipPlate;
        this.occupied = false;
    }

    public int getSlotNumber() {
        return slotNumber;
    }

    public String getCategory() {
        return category;
    }

    public String getHiddenVipPlate() {
        return hiddenVipPlate;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public void setOccupied(boolean occupied) {
        this.occupied = occupied;
    }

    public String getCurrentPlate() {
        return currentPlate;
    }

    public void setCurrentPlate(String currentPlate) {
        this.currentPlate = currentPlate;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public void setEntryTime(LocalDateTime entryTime) {
        this.entryTime = entryTime;
    }
}