package com.example.contract.presentation.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceViolationDto(
        UUID invoiceViolationId,
        UUID invoiceId,
        UUID violationId,
        BigDecimal amount,
        ViolationDto violation) {
}
