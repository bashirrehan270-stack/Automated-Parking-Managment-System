/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import com.mycompany.automatedparkinglotsystem.DailyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyReportRepository extends JpaRepository<DailyReport, LocalDate> {
    List<DailyReport> findAllByOrderByReportDateDesc();
    Optional<DailyReport> findTopByOrderByReportDateDesc();
}
