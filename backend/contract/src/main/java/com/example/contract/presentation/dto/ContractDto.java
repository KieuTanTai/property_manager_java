package com.example.contract.presentation.dto;

import com.example.contract.model.EContractStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ContractDto(
        UUID contractId,
        UUID contractAccountId,
        BigDecimal contractDeposit,
        BigDecimal contractRentalPrice,
        LocalDateTime contractPremiseReturnDate,
        EContractStatus contractStatus,
        LocalDateTime contractTerminationDate,
        LocalDateTime contractCreatedAt,
        LocalDateTime contractUpdatedAt,
        List<ViolationDto> contractViolations,
        List<InvoiceDto> contractInvoices,
        List<RegulationDto> contractRegulations) {
}
