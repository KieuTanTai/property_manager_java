package com.example.contract.presentation.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record InvoiceDetailDto(
        Integer invoiceDetailId,
        UUID invoiceDetailInvoiceId,
        UUID invoiceDetailPremiseId,
        BigDecimal invoiceDetailRentalPrice,
        BigDecimal invoiceDetailElectricityFee,
        BigDecimal invoiceDetailWaterFee,
        BigDecimal invoiceDetailGarbageFee,
        BigDecimal invoiceDetailTotalAmount) {
}
