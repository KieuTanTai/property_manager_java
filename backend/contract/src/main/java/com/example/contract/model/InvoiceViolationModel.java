package com.example.contract.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "invoice_violation",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_invoice_violation_violation_id", columnNames = "violation_id"))
public class InvoiceViolationModel {

    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "invoice_violation_id")
    private UUID invoiceViolationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private MonthlyInvoiceModel invoice;

    @Getter
    @Column(name = "violation_id", nullable = false, insertable = false, updatable = false)
    private UUID violationId;

    @Getter
    @Column(name = "amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Getter
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "violation_id", referencedColumnName = "contract_violation_id",
            nullable = false)
    private ContractViolationModel violation;

    protected InvoiceViolationModel() {
    }

    InvoiceViolationModel(MonthlyInvoiceModel invoice, ContractViolationModel violation) {
        this.invoice = invoice;
        this.violation = violation;
        this.violationId = violation.getViolationId();
        recalculateAmount();
    }

    public UUID getInvoiceId() { return invoice.getInvoiceId(); }

    BigDecimal recalculateAmount() {
        BigDecimal penalty = violation.getViolationPenaltyAmount();
        amount = violation.isViolationIsResolved() || violation.isViolationIsDeleted() || penalty == null
                ? BigDecimal.ZERO : penalty;
        return amount;
    }
}
