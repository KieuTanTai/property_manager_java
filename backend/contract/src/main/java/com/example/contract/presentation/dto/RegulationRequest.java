package com.example.contract.presentation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record RegulationRequest(
        @NotBlank @Size(max = 50) @JsonAlias("regulationName") String name,
        @Size(max = 255) @JsonAlias("regulationDescription") String description,
        @DecimalMin("0.00") @JsonAlias("regulationFineAmount") BigDecimal fineAmount,
        @JsonAlias("regulationIsActive") Boolean active) {
}
