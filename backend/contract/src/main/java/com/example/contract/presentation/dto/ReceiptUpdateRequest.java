package com.example.contract.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReceiptUpdateRequest(
        LocalDateTime paymentDate,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @Size(max = 250) String transactionInfo) {
}
