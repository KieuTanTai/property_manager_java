package com.example.contract.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ContractRequest(
        @NotNull UUID accountId,
        @NotNull @DecimalMin("0.01") BigDecimal deposit,
        @NotNull @DecimalMin("0.01") BigDecimal rentalPrice,
        @NotNull LocalDateTime premiseReturnDate,
        String status,
        LocalDateTime terminationDate,
        List<UUID> regulationIds,
        List<UUID> premiseIds) {
}
