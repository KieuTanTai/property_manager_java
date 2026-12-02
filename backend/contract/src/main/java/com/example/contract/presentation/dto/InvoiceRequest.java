package com.example.contract.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InvoiceRequest(
        @NotNull UUID invoiceId,
        @NotNull UUID contractId,
        @NotNull LocalDateTime paymentDate,
        @NotNull LocalDateTime dueDate,
        @DecimalMin("0") BigDecimal totalAmount,
        String status,
        @NotEmpty List<@Valid DetailRequest> details) {
}
