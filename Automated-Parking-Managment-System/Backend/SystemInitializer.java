/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class SystemInitializer implements CommandLineRunner {

    private final OperatorRepository operatorRepo;
    private final ParkingSlotRepository slotRepo;
    private final PasswordEncoder passwordEncoder;

    public SystemInitializer(OperatorRepository operatorRepo, ParkingSlotRepository slotRepo, PasswordEncoder passwordEncoder) {
        this.operatorRepo = operatorRepo;
        this.slotRepo = slotRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // 1. Seed 6 Shift Operators + 1 Admin with BCrypt Hashed Passwords
        if (operatorRepo.count() == 0) {
            operatorRepo.save(new Operator("ENT-01", "Ali Asghar", passwordEncoder.encode("AA9990"), "ENTRY"));
            operatorRepo.save(new Operator("ENT-02", "Ahmed Akber", passwordEncoder.encode("A.A110"), "ENTRY"));
            operatorRepo.save(new Operator("ENT-03", "Akbar Shah", passwordEncoder.encode("AS123"), "ENTRY"));

            operatorRepo.save(new Operator("EXT-01", "Saad Ahmed", passwordEncoder.encode("123"), "EXIT"));
            operatorRepo.save(new Operator("EXT-02", "Sami Asghar", passwordEncoder.encode("123"), "EXIT"));
            operatorRepo.save(new Operator("EXT-03", "Saim Ayub", passwordEncoder.encode("123"), "EXIT"));

            operatorRepo.save(new Operator("ADM-01", "Admin", passwordEncoder.encode("admin"), "ADMIN"));
        }

        // 2. Seed 10 Parking Slots (Zero Pre-Parked Cars)
        if (slotRepo.count() == 0) {
            slotRepo.save(new ParkingSlot(1, "RESERVED", "ICT-001"));
            slotRepo.save(new ParkingSlot(2, "RESERVED", "ICT-002"));

            slotRepo.save(new ParkingSlot(3, "BIKE", null));
            slotRepo.save(new ParkingSlot(4, "BIKE", null));
            slotRepo.save(new ParkingSlot(5, "BIKE", null));

            slotRepo.save(new ParkingSlot(6, "CAR", null));
            slotRepo.save(new ParkingSlot(7, "CAR", null));
            slotRepo.save(new ParkingSlot(8, "CAR", null));
            slotRepo.save(new ParkingSlot(9, "CAR", null));

            slotRepo.save(new ParkingSlot(10, "BIG", null));
        }
    }
}
