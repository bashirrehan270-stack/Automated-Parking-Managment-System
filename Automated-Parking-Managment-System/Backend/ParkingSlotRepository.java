/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Integer> {
    Optional<ParkingSlot> findByHiddenVipPlateIgnoreCase(String plate);
    Optional<ParkingSlot> findByCurrentPlateIgnoreCase(String plate);
    List<ParkingSlot> findByCategoryAndOccupiedFalseOrderBySlotNumberAsc(String category);
    List<ParkingSlot> findAllByOrderBySlotNumberAsc();
    long countByOccupiedTrue();
}

