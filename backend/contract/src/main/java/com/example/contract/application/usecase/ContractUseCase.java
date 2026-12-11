package com.example.contract.application.usecase;

import com.example.contract.model.ContractViolationModel;
import com.example.contract.model.EInvoiceStatus;
import com.example.contract.model.InvoiceDetailModel;
import com.example.contract.model.MonthlyInvoiceModel;
import com.example.contract.model.ReceiptModel;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ContractUseCase {

    ContractViolationModel addViolation(ContractViolationModel violation);

    ContractViolationModel updateViolation(
            UUID id, UUID contractId, String content, BigDecimal penalty, LocalDateTime date, LocalDateTime due);

    void deleteViolation(UUID violationId);

    MonthlyInvoiceModel addInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> details);

    MonthlyInvoiceModel updateInvoice(
            UUID id, UUID contractId, LocalDateTime paymentDate, LocalDateTime dueDate,
            BigDecimal totalAmount, EInvoiceStatus status, List<InvoiceDetailModel> details);

    ReceiptModel addReceipt(ReceiptModel receipt);

    ReceiptModel updateReceipt(ReceiptModel receipt);
}
