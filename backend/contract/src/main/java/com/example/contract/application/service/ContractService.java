package com.example.contract.application.service;

import com.example.contract.application.usecase.ContractUseCase;
import com.example.contract.model.*;
import com.example.contract.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ContractService implements ContractUseCase {

    private final ContractRepository contracts;
    private final InvoiceRepository invoices;
    private final InvoiceDetailRepository details;
    private final ReceiptRepository receipts;
    private final ViolationRepository violations;

    public ContractService(
            ContractRepository contracts,
            InvoiceRepository invoices,
            InvoiceDetailRepository details,
            ReceiptRepository receipts,
            ViolationRepository violations) {
        this.contracts = contracts;
        this.invoices = invoices;
        this.details = details;
        this.receipts = receipts;
        this.violations = violations;
    }

    @Override
    @Transactional
    public ContractViolationModel addViolation(ContractViolationModel violation) {
        validateViolation(violation, true);
        if (violation.isViolationIsResolved()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot create a resolved violation");
        }
        return violations.save(violation);
    }

    @Override
    @Transactional
    public ContractViolationModel updateViolation(ContractViolationModel violation) {
        validateViolation(violation, false);
        return violations.save(violation);
    }

    @Override
    @Transactional
    public MonthlyInvoiceModel addInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> invoiceDetails) {
        validateInvoice(invoice);
        if (invoiceDetails == null || invoiceDetails.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice details are required");
        }
        if (!contracts.existsById(invoice.getInvoiceContractId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found");
        }

        for (InvoiceDetailModel detail : invoiceDetails) {
            validateDetail(detail, invoice.getInvoiceId());
        }
        MonthlyInvoiceModel saved = invoices.save(invoice);
        for (InvoiceDetailModel detail : invoiceDetails) {
            details.save(detail);
        }
        return invoices.findById(saved.getInvoiceId()).orElse(saved);
    }

    @Override
    @Transactional
    public MonthlyInvoiceModel updateInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> invoiceDetails) {
        validateInvoice(invoice);
        if (!contracts.existsById(invoice.getInvoiceContractId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found");
        }
        if (!invoices.existsById(invoice.getInvoiceId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
        }
        if (invoiceDetails != null) {
            for (InvoiceDetailModel detail : invoiceDetails) {
                validateDetail(detail, invoice.getInvoiceId());
                Integer detailId = detail.getInvoiceDetailId();
                if (detailId == null || detailId <= 0) {
                    details.save(new InvoiceDetailModel(
                            invoice.getInvoiceId(),
                            detail.getInvoiceDetailPremiseId(),
                            detail.getInvoiceDetailRentalPrice(),
                            detail.getInvoiceDetailElectricityFee(),
                            detail.getInvoiceDetailWaterFee(),
                            detail.getInvoiceDetailGarbageFee()));
                    continue;
                }

                InvoiceDetailModel existing = details.findById(detailId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice detail not found"));
                if (!invoice.getInvoiceId().equals(existing.getInvoiceDetailInvoiceId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice detail belongs to a different invoice");
                }
                existing.updateFees(
                        detail.getInvoiceDetailPremiseId(),
                        detail.getInvoiceDetailRentalPrice(),
                        detail.getInvoiceDetailElectricityFee(),
                        detail.getInvoiceDetailWaterFee(),
                        detail.getInvoiceDetailGarbageFee());
                details.save(existing);
            }
        }
        invoices.save(invoice);
        return invoices.findById(invoice.getInvoiceId()).orElse(invoice);
    }

    @Override
    @Transactional
    public ReceiptModel addReceipt(ReceiptModel receipt) {
        validateReceipt(receipt);
        MonthlyInvoiceModel invoice = getPaidInvoice(receipt.getReceiptInvoiceId());
        ReceiptModel saved = receipts.save(receipt);
        invoice.setPaymentDate(receipt.getReceiptPaymentDate());
        invoices.save(invoice);
        return saved;
    }

    @Override
    @Transactional
    public ReceiptModel updateReceipt(ReceiptModel receipt) {
        validateReceipt(receipt);
        MonthlyInvoiceModel invoice = getPaidInvoice(receipt.getReceiptInvoiceId());
        ReceiptModel saved = receipts.save(receipt);
        invoice.setPaymentDate(receipt.getReceiptPaymentDate());
        invoices.save(invoice);
        return saved;
    }

    private MonthlyInvoiceModel getPaidInvoice(java.util.UUID invoiceId) {
        MonthlyInvoiceModel invoice = invoices.findById(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
        if (invoice.getInvoiceStatus() != EInvoiceStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Receipt can only be recorded for a paid invoice");
        }
        return invoice;
    }

    private void validateInvoice(MonthlyInvoiceModel invoice) {
        if (isEmpty(invoice.getInvoiceId()) || isEmpty(invoice.getInvoiceContractId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice and contract ids are required");
        }
        if (invoice.getInvoicePaymentDate() == null || invoice.getInvoiceDueDate() == null
                || invoice.getInvoiceDueDate().isBefore(invoice.getInvoicePaymentDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice due date must not precede its payment date");
        }
        if (invoice.getInvoiceTotalAmount() != null && invoice.getInvoiceTotalAmount().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice total amount cannot be negative");
        }
        if (invoice.getInvoiceStatus() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice status is required");
        }
    }

    private void validateDetail(InvoiceDetailModel detail, java.util.UUID invoiceId) {
        if (isEmpty(detail.getInvoiceDetailInvoiceId())
                || !invoiceId.equals(detail.getInvoiceDetailInvoiceId())
                || isEmpty(detail.getInvoiceDetailPremiseId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice and premise ids are required");
        }
        if (isNegative(detail.getInvoiceDetailRentalPrice())
                || isNegative(detail.getInvoiceDetailElectricityFee())
                || isNegative(detail.getInvoiceDetailWaterFee())
                || isNegative(detail.getInvoiceDetailGarbageFee())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice detail amounts cannot be negative");
        }
    }

    private void validateReceipt(ReceiptModel receipt) {
        if (isEmpty(receipt.getReceiptInvoiceId()) || isEmpty(receipt.getReceiptCreatedByAccountId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice and creator account ids are required");
        }
        if (receipt.getReceiptAmount() == null || receipt.getReceiptAmount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Receipt amount must be greater than zero");
        }
        if (receipt.getReceiptPaymentDate() == null || receipt.getReceiptPaymentDate().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment date cannot be in the future");
        }
        if (tooLong(receipt.getReceiptTransactionReference(), 100)
                || tooLong(receipt.getReceiptGatewayTransactionNumber(), 100)
                || tooLong(receipt.getReceiptTransactionInfo(), 250)
                || tooLong(receipt.getReceiptBankName(), 100)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more receipt fields exceed their maximum length");
        }
    }

    private void validateViolation(ContractViolationModel violation, boolean creating) {
        if (isEmpty(violation.getContractId()) || !contracts.existsById(violation.getContractId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found");
        }
        if (violation.getViolationContent() == null || violation.getViolationContent().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Violation content is required");
        }
        BigDecimal penalty = violation.getViolationPenaltyAmount();
        if (penalty != null && penalty.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Violation penalty amount cannot be negative");
        }
        if (violation.getViolationDate() == null || violation.getViolationDueDate() == null
                || violation.getViolationDueDate().isBefore(violation.getViolationDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Violation due date must be on or after violation date");
        }
        if (!creating && isEmpty(violation.getViolationId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Violation id is required");
        }
    }

    private boolean isNegative(BigDecimal value) {
        return value != null && value.signum() < 0;
    }

    private boolean tooLong(String value, int maxLength) {
        return value != null && value.length() > maxLength;
    }

    private boolean isEmpty(UUID id) {
        return id == null || new UUID(0, 0).equals(id);
    }
}
