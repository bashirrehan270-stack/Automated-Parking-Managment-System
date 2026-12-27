/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import jakarta.persistence.*;

@Entity
@Table(name = "operators")
public class Operator {
    @Id
    @Column(length = 20)
    private String workerId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String assignedGate; // "ENTRY", "EXIT", or "ADMIN"

    public Operator() {}

    public Operator(String workerId, String fullName, String passwordHash, String assignedGate) {
        this.workerId = workerId;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.assignedGate = assignedGate;
    }

    public String getWorkerId() { return workerId; }
    public String getFullName() { return fullName; }
    public String getPasswordHash() { return passwordHash; }
    public String getAssignedGate() { return assignedGate; }
}
