package com.example.contract.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "monthly_invoice")
public class MonthlyInvoiceModel implements Persistable<UUID> {

    @Id
    @Column(name = "invoice_id")
    private UUID invoiceId;
    @Transient
    private boolean newEntity = true;
    @Column(name = "invoice_contract_id", nullable = false)
    private UUID invoiceContractId;
    @Column(name = "invoice_payment_date", nullable = false)
    private LocalDateTime invoicePaymentDate;
    @Column(name = "invoice_due_date", nullable = false)
    private LocalDateTime invoiceDueDate;
    @Column(name = "invoice_total_amount", precision = 18, scale = 2)
    private BigDecimal invoiceTotalAmount;
    @Convert(converter = InvoiceStatusConverter.class)
    @Column(name = "invoice_status", nullable = false, length = 10)
    private EInvoiceStatus invoiceStatus = EInvoiceStatus.UNPAID;
    @Column(name = "invoice_created_at", insertable = false, updatable = false)
    private LocalDateTime invoiceCreatedAt;
    @Column(name = "invoice_updated_at", insertable = false, updatable = false)
    private LocalDateTime invoiceUpdatedAt;
    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "invoice_detail_invoice_id", referencedColumnName = "invoice_id", insertable = false, updatable = false)
    private List<InvoiceDetailModel> invoiceDetails = new ArrayList<>();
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

    public UUID getInvoiceId() {
        return invoiceId;
    }

    public UUID getInvoiceContractId() {
        return invoiceContractId;
    }

    public LocalDateTime getInvoicePaymentDate() {
        return invoicePaymentDate;
    }

    public LocalDateTime getInvoiceDueDate() {
        return invoiceDueDate;
    }

    public BigDecimal getInvoiceTotalAmount() {
        return invoiceTotalAmount;
    }

    public EInvoiceStatus getInvoiceStatus() {
        return invoiceStatus;
    }

    public LocalDateTime getInvoiceCreatedAt() {
        return invoiceCreatedAt;
    }

    public LocalDateTime getInvoiceUpdatedAt() {
        return invoiceUpdatedAt;
    }

    public List<InvoiceDetailModel> getInvoiceDetails() {
        return invoiceDetails;
    }

    public ReceiptModel getInvoiceReceipt() {
        return invoiceReceipt;
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        invoicePaymentDate = paymentDate;
    }

    public void update(UUID contractId, LocalDateTime payment, LocalDateTime due, BigDecimal total, EInvoiceStatus status) {
        invoiceContractId = contractId;
        invoicePaymentDate = payment;
        invoiceDueDate = due;
        invoiceTotalAmount = total;
        invoiceStatus = status;
    }
}
