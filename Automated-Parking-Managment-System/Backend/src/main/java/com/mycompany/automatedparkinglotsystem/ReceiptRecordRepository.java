package com.mycompany.automatedparkinglotsystem;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ReceiptRecordRepository extends JpaRepository<ReceiptRecord, Long> {

    List<ReceiptRecord> findByReceiptDate(LocalDate receiptDate);

}