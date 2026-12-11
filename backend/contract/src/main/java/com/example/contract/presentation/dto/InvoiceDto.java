package com.example.contract.presentation.dto;

import com.example.contract.model.EInvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InvoiceDto(
        UUID invoiceId,
        UUID invoiceContractId,
        LocalDateTime invoicePaymentDate,
        LocalDateTime invoiceDueDate,
        BigDecimal invoiceTotalAmount,
        EInvoiceStatus invoiceStatus,
        LocalDateTime invoiceCreatedAt,
        LocalDateTime invoiceUpdatedAt,
        List<InvoiceDetailDto> invoiceDetails,
        BigDecimal invoiceViolationTotalAmount,
        List<InvoiceViolationDto> invoiceViolations,
        ReceiptDto invoiceReceipt) {
}
