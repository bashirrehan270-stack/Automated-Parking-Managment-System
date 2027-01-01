package com.mycompany.automatedparkinglotsystem;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface MovementLogRepository extends JpaRepository<MovmentLog, Long> {

    long countByLogDate(LocalDate logDate);

    List<MovmentLog> findTop3ByLogDateOrderByDailySerialNoDesc(
            LocalDate logDate
    );
}