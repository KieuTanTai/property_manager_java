package com.example.contract.repository;

import com.example.contract.model.InvoiceViolationModel;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceViolationRepository extends JpaRepository<InvoiceViolationModel, UUID> {

    @Query("select link.invoice.invoiceId from InvoiceViolationModel link where link.violationId = :violationId")
    Optional<UUID> findInvoiceIdByViolationId(@Param("violationId") UUID violationId);
}
