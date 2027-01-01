package com.mycompany.automatedparkinglotsystem;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SystemInitializer implements CommandLineRunner {

    private final OperatorRepository operatorRepo;
    private final ParkingSlotRepository slotRepo;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public SystemInitializer(
            OperatorRepository operatorRepo,
            ParkingSlotRepository slotRepo,
            PasswordEncoder passwordEncoder,
            Environment environment) {

        this.operatorRepo = operatorRepo;
        this.slotRepo = slotRepo;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // Initialize 7 operators
        if (operatorRepo.count() == 0) {

            // Entry gate operators
            createOperator(
                    "ENT-01", "Ali Asghar",
                    "ENT_01_PASSWORD", "ENTRY");

            createOperator(
                    "ENT-02", "Ahmed Akber",
                    "ENT_02_PASSWORD", "ENTRY");

            createOperator(
                    "ENT-03", "Akbar Shah",
                    "ENT_03_PASSWORD", "ENTRY");

            // Exit gate operators
            createOperator(
                    "EXT-01", "Saad Ahmed",
                    "EXT_01_PASSWORD", "EXIT");

            createOperator(
                    "EXT-02", "Sami Asghar",
                    "EXT_02_PASSWORD", "EXIT");

            createOperator(
                    "EXT-03", "Saim Ayub",
                    "EXT_03_PASSWORD", "EXIT");

            // Administrator
            createOperator(
                    "ADM-01", "Admin",
                    "ADMIN_PASSWORD", "ADMIN");
        }

        // Initialize 10 empty parking slots
        if (slotRepo.count() == 0) {

            // Reserved VIP slots
            slotRepo.save(
                    new ParkingSlot(1, "RESERVED", "ICT-001"));

            slotRepo.save(
                    new ParkingSlot(2, "RESERVED", "ICT-002"));

            // Bike slots
            slotRepo.save(new ParkingSlot(3, "BIKE", null));
            slotRepo.save(new ParkingSlot(4, "BIKE", null));
            slotRepo.save(new ParkingSlot(5, "BIKE", null));

            // Car slots
            slotRepo.save(new ParkingSlot(6, "CAR", null));
            slotRepo.save(new ParkingSlot(7, "CAR", null));
            slotRepo.save(new ParkingSlot(8, "CAR", null));
            slotRepo.save(new ParkingSlot(9, "CAR", null));

            // Big vehicle slot
            slotRepo.save(new ParkingSlot(10, "BIG", null));
        }
    }

    private void createOperator(
            String workerId,
            String fullName,
            String passwordVariable,
            String assignedGate) {

        String password =
                environment.getRequiredProperty(passwordVariable);

        if (password.isBlank()) {
            throw new IllegalStateException(
                    "Missing password configuration: "
                    + passwordVariable
            );
        }

        operatorRepo.save(
                new Operator(
                        workerId,
                        fullName,
                        passwordEncoder.encode(password),
                        assignedGate
                )
        );
    }
}