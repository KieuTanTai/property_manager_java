package com.example.contract.repository;

import com.example.contract.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface InvoiceRepository extends JpaRepository<MonthlyInvoiceModel, UUID> {

    List<MonthlyInvoiceModel> findByInvoiceContractId(UUID contractId);

    List<MonthlyInvoiceModel> findByInvoiceStatus(EInvoiceStatus status);
    List<MonthlyInvoiceModel> findByInvoiceStatus(EInvoiceStatus status, Pageable page);
    List<MonthlyInvoiceModel> findByInvoiceStatusAndInvoiceIdLessThan(EInvoiceStatus status, UUID cursor, Pageable page);
    List<MonthlyInvoiceModel> findByInvoiceIdLessThan(UUID cursor, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invoice from MonthlyInvoiceModel invoice where invoice.invoiceId = :invoiceId")
    Optional<MonthlyInvoiceModel> findByIdForUpdate(@Param("invoiceId") UUID invoiceId);
}
