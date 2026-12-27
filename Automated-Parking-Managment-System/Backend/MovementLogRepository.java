/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.automatedparkinglotsystem;

import com.mycompany.automatedparkinglotsystem.MovmentLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface MovementLogRepository extends JpaRepository<MovmentLog, Long> {
    long countByLogDate(LocalDate logDate);
    List<MovmentLog> findTop3ByLogDateOrderByDailySerialNoDesc(LocalDate logDate);
}
