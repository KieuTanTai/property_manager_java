package com.example.contract.repository;

import com.example.contract.model.ReceiptModel;
import com.example.shared.enums.EReceiptPaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;
import java.time.LocalDateTime;

public interface ReceiptRepository extends JpaRepository<ReceiptModel, UUID> {

    Optional<ReceiptModel> findByReceiptInvoiceId(UUID invoiceId);

    List<ReceiptModel> findByReceiptCreatedByAccountId(UUID accountId);
    List<ReceiptModel> findByReceiptIdIn(Collection<UUID> ids);
    List<ReceiptModel> findByReceiptPaymentMethod(EReceiptPaymentMethod method);
    List<ReceiptModel> findByReceiptPaymentDateGreaterThanEqualAndReceiptPaymentDateLessThan(LocalDateTime from, LocalDateTime until, Pageable page);
    List<ReceiptModel> findByReceiptIdLessThan(UUID cursor, Pageable page);
    List<ReceiptModel> findByReceiptPaymentDateGreaterThanEqualAndReceiptPaymentDateLessThanAndReceiptIdLessThan(LocalDateTime from, LocalDateTime until, UUID cursor, Pageable page);
}
