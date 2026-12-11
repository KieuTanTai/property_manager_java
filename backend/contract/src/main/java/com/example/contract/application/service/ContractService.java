package com.example.contract.application.service;

import com.example.contract.application.usecase.ContractUseCase;
import com.example.contract.model.*;
import com.example.contract.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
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
    private final InvoiceViolationRepository invoiceViolations;

    public ContractService(
            ContractRepository contracts,
            InvoiceRepository invoices,
            InvoiceDetailRepository details,
            ReceiptRepository receipts,
            ViolationRepository violations,
            InvoiceViolationRepository invoiceViolations) {
        this.contracts = contracts;
        this.invoices = invoices;
        this.details = details;
        this.receipts = receipts;
        this.violations = violations;
        this.invoiceViolations = invoiceViolations;
    }

    @Override
    @Transactional
    public ContractViolationModel addViolation(ContractViolationModel violation) {
        validateViolation(violation);
        if (violation.isViolationIsResolved()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot create a resolved violation");
        }
        return violations.save(violation);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public ContractViolationModel updateViolation(
            UUID id, UUID contractId, String content, BigDecimal penalty, LocalDateTime date, LocalDateTime due) {
        ContractViolationModel violation = getViolationForChange(id);
        if (!violation.getContractId().equals(contractId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A violation cannot be moved to another contract");
        }
        if (isNegative(penalty)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Violation penalty amount cannot be negative");
        }
        MonthlyInvoiceModel invoice = getInvoiceForViolationChange(id);
        violation.update(content, penalty,
                date == null ? violation.getViolationDate() : date,
                due == null ? violation.getViolationDueDate() : due);
        validateViolation(violation);
        if (invoice != null) {
            invoice.recalculateViolationTotal();
        }
        return violation;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void deleteViolation(UUID violationId) {
        ContractViolationModel violation = getViolationForChange(violationId);
        MonthlyInvoiceModel invoice = getInvoiceForViolationChange(violationId);
        violation.markDeleted();
        if (invoice != null) {
            invoice.recalculateViolationTotal();
        }
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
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
        violations.findUnbilledForContractForUpdate(invoice.getInvoiceContractId())
                .forEach(invoice::addViolation);
        invoice.setInvoiceTotalAmount(sumDetailAmounts(invoiceDetails).add(invoice.getInvoiceViolationTotalAmount()));
        if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID) {
            invoice.resolveViolations();
        }

        MonthlyInvoiceModel saved = invoices.save(invoice);
        saved.getInvoiceDetails().addAll(details.saveAll(invoiceDetails));
        return saved;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MonthlyInvoiceModel updateInvoice(
            UUID id, UUID contractId, LocalDateTime paymentDate, LocalDateTime dueDate,
            BigDecimal totalAmount, EInvoiceStatus status, List<InvoiceDetailModel> invoiceDetails) {
        MonthlyInvoiceModel invoice = invoices.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
        if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A paid invoice cannot be changed");
        }
        if (!invoice.getInvoiceContractId().equals(contractId) && !invoice.getInvoiceViolations().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An invoice with violations cannot be moved to another contract");
        }

        invoice.update(contractId, paymentDate, dueDate,
                totalAmount == null ? invoice.getInvoiceTotalAmount() : totalAmount,
                status == null ? invoice.getInvoiceStatus() : status);
        validateInvoice(invoice);
        if (!contracts.existsById(contractId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found");
        }
        if (invoiceDetails != null) {
            for (InvoiceDetailModel detail : invoiceDetails) {
                validateDetail(detail, id);
                Integer detailId = detail.getInvoiceDetailId();
                if (detailId == null || detailId <= 0) {
                    invoice.getInvoiceDetails().add(details.save(new InvoiceDetailModel(
                            id,
                            detail.getInvoiceDetailPremiseId(),
                            detail.getInvoiceDetailRentalPrice(),
                            detail.getInvoiceDetailElectricityFee(),
                            detail.getInvoiceDetailWaterFee(),
                            detail.getInvoiceDetailGarbageFee())));
                    continue;
                }

                InvoiceDetailModel existing = details.findById(detailId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice detail not found"));
                if (!id.equals(existing.getInvoiceDetailInvoiceId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice detail belongs to a different invoice");
                }
                existing.updateFees(
                        detail.getInvoiceDetailPremiseId(),
                        detail.getInvoiceDetailRentalPrice(),
                        detail.getInvoiceDetailElectricityFee(),
                        detail.getInvoiceDetailWaterFee(),
                        detail.getInvoiceDetailGarbageFee());
            }
            invoice.setInvoiceTotalAmount(sumDetailAmounts(invoice.getInvoiceDetails())
                    .add(invoice.getInvoiceViolationTotalAmount()));
        }
        if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID) {
            invoice.resolveViolations();
        }
        return invoice;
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

    private static BigDecimal sumDetailAmounts(List<InvoiceDetailModel> invoiceDetails) {
        return invoiceDetails.stream()
                .map(detail -> detail.getInvoiceDetailRentalPrice()
                        .add(detail.getInvoiceDetailElectricityFee())
                        .add(detail.getInvoiceDetailWaterFee())
                        .add(detail.getInvoiceDetailGarbageFee()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private ContractViolationModel getViolationForChange(UUID id) {
        ContractViolationModel violation = violations.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Violation not found"));
        if (violation.isViolationIsResolved() || violation.isViolationIsDeleted()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A resolved or deleted violation cannot be changed");
        }
        return violation;
    }

    private MonthlyInvoiceModel getInvoiceForViolationChange(UUID violationId) {
        return invoiceViolations.findInvoiceIdByViolationId(violationId).map(invoiceId -> {
            MonthlyInvoiceModel invoice = invoices.findByIdForUpdate(invoiceId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"));
            if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A violation on a paid invoice cannot be changed");
            }
            return invoice;
        }).orElse(null);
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

    private void validateViolation(ContractViolationModel violation) {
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
