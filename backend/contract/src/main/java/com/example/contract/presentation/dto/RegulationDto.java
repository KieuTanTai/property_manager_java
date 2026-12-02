package com.example.contract.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record RegulationDto(
        UUID regulationId,
        String regulationName,
        String regulationDescription,
        BigDecimal regulationFineAmount,
        boolean regulationIsActive,
        LocalDateTime regulationCreatedAt,
        LocalDateTime regulationUpdatedAt) {
}
