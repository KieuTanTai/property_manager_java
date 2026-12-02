package com.example.contract.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ReceiptDto(
        UUID receiptId,
        UUID receiptInvoiceId,
        UUID receiptCreatedByAccountId,
        String receiptPaymentMethod,
        BigDecimal receiptAmount,
        LocalDateTime receiptPaymentDate,
        String receiptTransactionReference,
        String receiptGatewayTransactionNumber,
        String receiptTransactionInfo,
        String receiptBankName,
        LocalDateTime receiptCreatedAt,
        LocalDateTime receiptUpdatedAt) {
}
