package com.example.contract.presentation.dto;

import com.example.contract.model.*;

public final class ContractApiMapper {

    private ContractApiMapper() {
    }

    public static ContractDto from(ContractModel model) {
        return from(model, true, true);
    }

    public static ContractDto from(
            ContractModel model, boolean includeViolations, boolean includeInvoices) {
        return new ContractDto(
                model.getContractId(),
                model.getContractAccountId(),
                model.getContractDeposit(),
                model.getContractRentalPrice(),
                model.getContractPremiseReturnDate(),
                model.getContractStatus().toValue(),
                model.getContractTerminationDate(),
                model.getContractCreatedAt(),
                model.getContractUpdatedAt(),
                includeViolations
                        ? model.getContractViolations().stream().map(ContractApiMapper::from).toList()
                        : null,
                includeInvoices
                        ? model.getContractInvoices().stream()
                                .map(invoice -> from(invoice, true, true))
                                .toList()
                        : null,
                model.getContractRegulations().stream().map(ContractApiMapper::from).toList());
    }

    public static ViolationDto from(ContractViolationModel model) {
        return new ViolationDto(
                model.getViolationId(),
                model.getContractId(),
                model.getViolationContent(),
                model.getViolationPenaltyAmount(),
                model.getViolationDate(),
                model.getViolationDueDate(),
                model.isViolationIsResolved(),
                model.isViolationIsDeleted());
    }

    public static RegulationDto from(RegulationModel model) {
        return new RegulationDto(
                model.getRegulationId(),
                model.getRegulationName(),
                model.getRegulationDescription(),
                model.getRegulationFineAmount(),
                model.isRegulationIsActive(),
                model.getRegulationCreatedAt(),
                model.getRegulationUpdatedAt());
    }

    public static InvoiceDto from(MonthlyInvoiceModel model) {
        return from(model, true, true);
    }

    public static InvoiceDto from(
            MonthlyInvoiceModel model, boolean includeDetails, boolean includeReceipt) {
        return new InvoiceDto(
                model.getInvoiceId(),
                model.getInvoiceContractId(),
                model.getInvoicePaymentDate(),
                model.getInvoiceDueDate(),
                model.getInvoiceTotalAmount(),
                model.getInvoiceStatus(),
                model.getInvoiceCreatedAt(),
                model.getInvoiceUpdatedAt(),
                includeDetails
                        ? model.getInvoiceDetails().stream().map(ContractApiMapper::from).toList()
                        : null,
                model.getInvoiceViolationTotalAmount(),
                includeDetails
                        ? model.getInvoiceViolations().stream().map(ContractApiMapper::from).toList()
                        : null,
                includeReceipt && model.getInvoiceReceipt() != null
                        ? from(model.getInvoiceReceipt())
                        : null);
    }

    public static InvoiceViolationDto from(InvoiceViolationModel model) {
        return new InvoiceViolationDto(
                model.getInvoiceViolationId(),
                model.getInvoiceId(),
                model.getViolationId(),
                model.getAmount(),
                model.getViolation() == null ? null : from(model.getViolation()));
    }

    public static InvoiceDetailDto from(InvoiceDetailModel model) {
        return new InvoiceDetailDto(
                model.getInvoiceDetailId(),
                model.getInvoiceDetailInvoiceId(),
                model.getInvoiceDetailPremiseId(),
                model.getInvoiceDetailRentalPrice(),
                model.getInvoiceDetailElectricityFee(),
                model.getInvoiceDetailWaterFee(),
                model.getInvoiceDetailGarbageFee(),
                model.getInvoiceDetailTotalAmount());
    }

    public static ReceiptDto from(ReceiptModel model) {
        return new ReceiptDto(
                model.getReceiptId(),
                model.getReceiptInvoiceId(),
                model.getReceiptCreatedByAccountId(),
                model.getReceiptPaymentMethod(),
                model.getReceiptAmount(),
                model.getReceiptPaymentDate(),
                model.getReceiptTransactionReference(),
                model.getReceiptGatewayTransactionNumber(),
                model.getReceiptTransactionInfo(),
                model.getReceiptBankName(),
                model.getReceiptCreatedAt(),
                model.getReceiptUpdatedAt());
    }

    public static ContactDto from(ContactInfoModel model) {
        return new ContactDto(
                model.getContactInfoId(),
                model.getContactInfoEmail(),
                model.getContactInfoPhone(),
                model.getContactInfoAddress(),
                model.getContactSocialLink(),
                model.getContactInfoCreatedAt(),
                model.getContactInfoUpdatedAt());
    }
}
