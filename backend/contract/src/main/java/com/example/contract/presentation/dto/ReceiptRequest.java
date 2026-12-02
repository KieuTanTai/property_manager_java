package com.example.contract.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ReceiptRequest(
        @NotNull UUID invoiceId,
        @NotNull UUID createdByAccountId,
        @NotBlank String paymentMethod,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        LocalDateTime paymentDate,
        @Size(max = 100) String transactionReference,
        @Size(max = 100) String gatewayTransactionNumber,
        @Size(max = 250) String transactionInfo,
        @Size(max = 100) String bankName) {
}
