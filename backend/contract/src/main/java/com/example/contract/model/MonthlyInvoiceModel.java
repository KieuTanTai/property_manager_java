package com.example.contract.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "monthly_invoice")
public class MonthlyInvoiceModel implements Persistable<UUID> {

    @Getter
    @Id
    @Column(name = "invoice_id")
    private UUID invoiceId;
    @Transient
    private boolean newEntity = true;
    @Getter
    @Column(name = "invoice_contract_id", nullable = false)
    private UUID invoiceContractId;
    @Getter
    @Column(name = "invoice_payment_date", nullable = false)
    private LocalDateTime invoicePaymentDate;
    @Getter
    @Column(name = "invoice_due_date", nullable = false)
    private LocalDateTime invoiceDueDate;
    @Setter
    @Getter
    @Column(name = "invoice_total_amount", precision = 18, scale = 2)
    private BigDecimal invoiceTotalAmount;
    @Getter
    @Column(name = "invoice_violation_total_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal invoiceViolationTotalAmount = BigDecimal.ZERO;
    @Getter
    @Convert(converter = InvoiceStatusConverter.class)
    @Column(name = "invoice_status", nullable = false, length = 10)
    private EInvoiceStatus invoiceStatus = EInvoiceStatus.UNPAID;
    @Getter
    @Column(name = "invoice_created_at", insertable = false, updatable = false)
    private LocalDateTime invoiceCreatedAt;
    @Getter
    @Column(name = "invoice_updated_at", insertable = false, updatable = false)
    private LocalDateTime invoiceUpdatedAt;
    @Getter
    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "invoice_detail_invoice_id", referencedColumnName = "invoice_id", insertable = false, updatable = false)
    private List<InvoiceDetailModel> invoiceDetails = new ArrayList<>();
    @Getter
    @OneToMany(mappedBy = "invoice", cascade = CascadeType.PERSIST, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    private List<InvoiceViolationModel> invoiceViolations = new ArrayList<>();
    @Getter
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "invoice_id", referencedColumnName = "receipt_invoice_id", insertable = false, updatable = false)
    private ReceiptModel invoiceReceipt;

    protected MonthlyInvoiceModel() {
    }

    public MonthlyInvoiceModel(UUID contractId, LocalDateTime paymentDate, LocalDateTime dueDate, BigDecimal total, EInvoiceStatus status) {
        invoiceId = UUID.randomUUID();
        invoiceContractId = contractId;
        invoicePaymentDate = paymentDate;
        invoiceDueDate = dueDate;
        invoiceTotalAmount = total;
        invoiceStatus = status;
    }

    public MonthlyInvoiceModel(UUID id, UUID contractId, LocalDateTime paymentDate, LocalDateTime dueDate, BigDecimal total, EInvoiceStatus status) {
        this.invoiceId = id == null ? UUID.randomUUID() : id;
        update(contractId, paymentDate, dueDate, total, status);
    }

    @Override
    @Transient
    public UUID getId() {
        return invoiceId;
    }

    @Override
    @Transient
    public boolean isNew() {
        return newEntity;
    }

    @PrePersist
    @PostLoad
    private void markNotNew() {
        newEntity = false;
    }

    public void addViolation(ContractViolationModel violation) {
        InvoiceViolationModel link = new InvoiceViolationModel(this, violation);
        invoiceViolations.add(link);
        invoiceViolationTotalAmount = invoiceViolationTotalAmount.add(link.getAmount());
    }

    public void recalculateViolationTotal() {
        BigDecimal total = invoiceTotalAmount == null ? BigDecimal.ZERO : invoiceTotalAmount;
        BigDecimal previousViolationTotal = invoiceViolationTotalAmount;
        invoiceViolationTotalAmount = invoiceViolations.stream()
                .map(InvoiceViolationModel::recalculateAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        invoiceTotalAmount = total.subtract(previousViolationTotal).add(invoiceViolationTotalAmount);
    }

    public void resolveViolations() {
        invoiceViolations.forEach(link -> link.getViolation().setViolationIsResolved(true));
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        invoicePaymentDate = paymentDate;
    }

    public void setStatus(EInvoiceStatus status) { invoiceStatus = status; }

    public void update(UUID contractId, LocalDateTime payment, LocalDateTime due, BigDecimal total, EInvoiceStatus status) {
        invoiceContractId = contractId;
        invoicePaymentDate = payment;
        invoiceDueDate = due;
        invoiceTotalAmount = total;
        invoiceStatus = status;
    }
}
