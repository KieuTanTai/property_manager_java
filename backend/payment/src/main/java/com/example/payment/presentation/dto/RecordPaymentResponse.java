package com.example.payment.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

public record RecordPaymentResponse(
        UUID paymentTransactionId,
        UUID invoiceId,
        UUID accountId,
        BigDecimal amount,
        String currency,
        String status,
        String txnRef,
        String paymentUrl,
        String gatewayTransactionNumber,
        String bankCode,
        String bankTranNo,
        String responseCode,
        String transactionStatusCode,
        String cardType,
        String orderInfo,
        OffsetDateTime payDate,
        OffsetDateTime expiresAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {
    public static RecordPaymentResponse from(com.example.payment.model.PaymentTransactionModel transaction,
                                             String paymentUrl) {
        return new RecordPaymentResponse(
                transaction.getPaymentTransactionId(),
                transaction.getPaymentInvoiceId(),
                transaction.getPaymentAccountId(),
                transaction.getPaymentAmount(),
                transaction.getPaymentCurrency(),
                transaction.getPaymentStatus().value(),
                transaction.getPaymentTxnRef(),
                paymentUrl,
                transaction.getPaymentGatewayTransactionNumber(),
                transaction.getPaymentBankCode(),
                transaction.getPaymentBankTranNo(),
                transaction.getPaymentResponseCode(),
                transaction.getPaymentTransactionStatusCode(),
                transaction.getPaymentCardType(),
                transaction.getPaymentOrderInfo(),
                utc(transaction.getPaymentPayDate()),
                utc(transaction.getPaymentExpiresAt()),
                utc(transaction.getPaymentCreatedAt()),
                utc(transaction.getPaymentUpdatedAt()));
    }

    private static OffsetDateTime utc(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }
}
