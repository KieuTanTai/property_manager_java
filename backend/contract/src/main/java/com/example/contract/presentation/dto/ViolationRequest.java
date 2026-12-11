package com.example.contract.presentation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ViolationRequest(
        @NotNull UUID contractId,
        @NotBlank @Size(max = 1000) @JsonAlias("violationContent") String content,
        @DecimalMin("0.00") @JsonAlias("violationPenaltyAmount") BigDecimal penaltyAmount,
        LocalDateTime violationDate,
        @JsonAlias("violationDueDate") LocalDateTime dueDate,
        @JsonAlias("violationIsResolved") Boolean resolved) {
}
