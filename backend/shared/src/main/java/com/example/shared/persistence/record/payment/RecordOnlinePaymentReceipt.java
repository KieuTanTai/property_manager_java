package com.example.shared.persistence.record.payment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RecordOnlinePaymentReceipt(
        UUID invoiceId,
        UUID accountId,
        BigDecimal amount,
        OffsetDateTime paymentDate,
        String transactionReference,
        String gatewayTransactionNumber,
        String transactionInfo,
        String bankName) {
}
