package com.example.payment.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

public record RecordInvoicePaymentStatusResponse(
        UUID invoiceId,
        boolean isPaid,
        UUID paymentTransactionId,
        String txnRef,
        String status,
        BigDecimal amount,
        OffsetDateTime payDate) {
    public static RecordInvoicePaymentStatusResponse from(
            UUID invoiceId, com.example.payment.model.PaymentTransactionModel transaction) {
        return new RecordInvoicePaymentStatusResponse(
                invoiceId,
                transaction != null && transaction.isSucceeded(),
                transaction == null ? null : transaction.getPaymentTransactionId(),
                transaction == null ? null : transaction.getPaymentTxnRef(),
                transaction == null ? null : transaction.getPaymentStatus().value(),
                transaction == null ? null : transaction.getPaymentAmount(),
                transaction == null || transaction.getPaymentPayDate() == null
                        ? null : transaction.getPaymentPayDate().atOffset(ZoneOffset.UTC));
    }
}
