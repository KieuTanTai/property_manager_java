package com.example.contract.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record DetailRequest(
        @NotNull UUID premiseId,
        @PositiveOrZero Integer detailId,
        @DecimalMin("0") BigDecimal rentalPrice,
        @DecimalMin("0") BigDecimal electricityFee,
        @DecimalMin("0") BigDecimal waterFee,
        @DecimalMin("0") BigDecimal garbageFee) {
}
