package com.example.payment.model;

import java.time.LocalDateTime;

public record PaymentSettlement(
        EPaymentStatus status,
        String gatewayTransactionNumber,
        String bankCode,
        String bankTranNo,
        String responseCode,
        String transactionStatusCode,
        String cardType,
        String orderInfo,
        LocalDateTime payDate) {
}
