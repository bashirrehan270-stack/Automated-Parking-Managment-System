package com.mycompany.automatedparkinglotsystem;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Integer> {

    Optional<ParkingSlot> findByHiddenVipPlateIgnoreCase(String plate);

    Optional<ParkingSlot> findByCurrentPlateIgnoreCase(String plate);

    List<ParkingSlot> findByCategoryAndOccupiedFalseOrderBySlotNumberAsc(
            String category
    );

    List<ParkingSlot> findAllByOrderBySlotNumberAsc();

    long countByOccupiedTrue();
}