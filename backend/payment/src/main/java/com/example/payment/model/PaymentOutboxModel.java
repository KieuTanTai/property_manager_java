package com.example.payment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "payment_outbox", indexes = {
        @Index(name = "idx_payment_outbox_poll", columnList = "processing_status, available_at, created_at"),
        @Index(name = "idx_payment_outbox_invoice", columnList = "payment_invoice_id, created_at"),
        @Index(name = "idx_payment_outbox_transaction", columnList = "payment_transaction_id")
})
public class PaymentOutboxModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "payment_outbox_id", nullable = false)
    private UUID paymentOutboxId;

    @Column(name = "payment_transaction_id", nullable = false)
    private UUID paymentTransactionId;

    @Column(name = "payment_invoice_id", nullable = false)
    private UUID paymentInvoiceId;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "payment_transaction_id", insertable = false, updatable = false)
    private PaymentTransactionModel paymentTransaction;

    @ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @JoinColumn(name = "payment_invoice_id", insertable = false, updatable = false)
    private PaymentInvoiceReference paymentInvoice;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "event_payload", nullable = false, columnDefinition = "json")
    private String eventPayload;

    @Column(name = "processing_status", nullable = false, length = 20)
    private String processingStatus = "pending";

    @Column(name = "attempt_count", nullable = false)
    private long attemptCount;

    @Column(name = "available_at", nullable = false)
    private LocalDateTime availableAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected PaymentOutboxModel() {
    }

    public PaymentOutboxModel(UUID transactionId, UUID invoiceId, String eventType, String eventPayload) {
        paymentTransactionId = transactionId;
        paymentInvoiceId = invoiceId;
        this.eventType = eventType;
        this.eventPayload = eventPayload;
    }

    @jakarta.persistence.PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        availableAt = now;
        createdAt = now;
        updatedAt = now;
    }

    @jakarta.persistence.PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
