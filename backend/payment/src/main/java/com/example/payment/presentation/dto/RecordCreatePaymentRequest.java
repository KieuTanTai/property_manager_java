package com.example.payment.presentation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record RecordCreatePaymentRequest(
        @NotNull UUID invoiceId,
        @NotNull UUID accountId,
        @NotNull @DecimalMin("5000.00") @DecimalMax("1000000000.00") BigDecimal amount,
        @Size(max = 255) String description,
        String bankCode,
        String language) {
}
