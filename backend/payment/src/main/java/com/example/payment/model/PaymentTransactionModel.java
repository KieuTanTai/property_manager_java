package com.example.payment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "payment_transaction",
        uniqueConstraints = @UniqueConstraint(name = "uk_payment_txn_ref", columnNames = "payment_txn_ref"),
        indexes = {
                @Index(name = "idx_payment_invoice_id", columnList = "payment_invoice_id"),
                @Index(name = "idx_payment_account_id", columnList = "payment_account_id"),
                @Index(name = "idx_payment_status", columnList = "payment_status"),
                @Index(name = "idx_payment_created_at", columnList = "payment_created_at")
        })
public class PaymentTransactionModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "payment_transaction_id", nullable = false)
    private UUID paymentTransactionId;

    @Column(name = "payment_invoice_id", nullable = false)
    private UUID paymentInvoiceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_invoice_id", insertable = false, updatable = false)
    private PaymentInvoiceReference paymentInvoice;

    @Column(name = "payment_account_id", nullable = false)
    private UUID paymentAccountId;

    @Column(name = "payment_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal paymentAmount;

    @Convert(converter = PaymentStatusConverter.class)
    @Column(name = "payment_status", nullable = false, length = 20)
    private EPaymentStatus paymentStatus = EPaymentStatus.PENDING;

    @Column(name = "payment_currency", nullable = false, length = 3)
    private String paymentCurrency = "VND";

    @Column(name = "payment_txn_ref", length = 50)
    private String paymentTxnRef;

    @Column(name = "payment_gateway_transaction_number", length = 100)
    private String paymentGatewayTransactionNumber;

    @Column(name = "payment_bank_code", length = 20)
    private String paymentBankCode;

    @Column(name = "payment_bank_tran_no", length = 100)
    private String paymentBankTranNo;

    @Column(name = "payment_response_code", length = 10)
    private String paymentResponseCode;

    @Column(name = "payment_transaction_status_code", length = 10)
    private String paymentTransactionStatusCode;

    @Column(name = "payment_card_type", length = 50)
    private String paymentCardType;

    @Column(name = "payment_order_info", length = 255)
    private String paymentOrderInfo;

    @Column(name = "payment_pay_date")
    private LocalDateTime paymentPayDate;

    @Column(name = "payment_expires_at", nullable = false)
    private LocalDateTime paymentExpiresAt;

    @Column(name = "payment_created_at", nullable = false, updatable = false)
    private LocalDateTime paymentCreatedAt;

    @Column(name = "payment_updated_at", nullable = false)
    private LocalDateTime paymentUpdatedAt;

    protected PaymentTransactionModel() {
    }

    public PaymentTransactionModel(UUID invoiceId, UUID accountId, BigDecimal amount,
                                   String orderInfo, LocalDateTime expiresAt) {
        paymentInvoiceId = invoiceId;
        paymentAccountId = accountId;
        paymentAmount = amount;
        paymentOrderInfo = orderInfo;
        paymentExpiresAt = expiresAt;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        paymentCreatedAt = now;
        paymentUpdatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        paymentUpdatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public UUID getPaymentTransactionId() { return paymentTransactionId; }
    public UUID getPaymentInvoiceId() { return paymentInvoiceId; }
    public UUID getPaymentAccountId() { return paymentAccountId; }
    public BigDecimal getPaymentAmount() { return paymentAmount; }
    public EPaymentStatus getPaymentStatus() { return paymentStatus; }
    public String getPaymentCurrency() { return paymentCurrency; }
    public String getPaymentTxnRef() { return paymentTxnRef; }
    public String getPaymentGatewayTransactionNumber() { return paymentGatewayTransactionNumber; }
    public String getPaymentBankCode() { return paymentBankCode; }
    public String getPaymentBankTranNo() { return paymentBankTranNo; }
    public String getPaymentResponseCode() { return paymentResponseCode; }
    public String getPaymentTransactionStatusCode() { return paymentTransactionStatusCode; }
    public String getPaymentCardType() { return paymentCardType; }
    public String getPaymentOrderInfo() { return paymentOrderInfo; }
    public LocalDateTime getPaymentPayDate() { return paymentPayDate; }
    public LocalDateTime getPaymentExpiresAt() { return paymentExpiresAt; }
    public LocalDateTime getPaymentCreatedAt() { return paymentCreatedAt; }
    public LocalDateTime getPaymentUpdatedAt() { return paymentUpdatedAt; }

    public void setPaymentTxnRef(String paymentTxnRef) { this.paymentTxnRef = paymentTxnRef; }
    public boolean isSucceeded() { return paymentStatus == EPaymentStatus.SUCCEEDED; }
    public boolean isFinalized() {
        return paymentStatus == EPaymentStatus.SUCCEEDED
                || paymentStatus == EPaymentStatus.FAILED
                || paymentStatus == EPaymentStatus.EXPIRED
                || paymentStatus == EPaymentStatus.NEEDS_REVIEW;
    }
}
