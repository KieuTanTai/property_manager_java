package com.example.contract.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ViolationDto(
        UUID violationId,
        UUID contractId,
        String violationContent,
        BigDecimal violationPenaltyAmount,
        LocalDateTime violationDate,
        LocalDateTime violationDueDate,
        boolean violationIsResolved,
        boolean violationIsDeleted) {
}
