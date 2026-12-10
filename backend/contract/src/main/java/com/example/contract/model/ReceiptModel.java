package com.example.contract.model;

import com.example.shared.enums.EReceiptPaymentMethod;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "receipt")
public class ReceiptModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "receipt_id")
    private UUID receiptId;
    @Column(name = "receipt_invoice_id", nullable = false, unique = true)
    private UUID receiptInvoiceId;
    @Column(name = "receipt_created_by_account_id", nullable = false)
    private UUID receiptCreatedByAccountId;
    @Convert(converter = ReceiptMethodConverter.class)
    @Column(name = "receipt_payment_method", nullable = false, length = 10)
    private EReceiptPaymentMethod receiptPaymentMethod = EReceiptPaymentMethod.CASH;
    @Column(name = "receipt_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal receiptAmount;
    @Column(name = "receipt_payment_date", nullable = false)
    private LocalDateTime receiptPaymentDate;
    @Column(name = "receipt_transaction_reference", length = 100)
    private String receiptTransactionReference;
    @Column(name = "receipt_gateway_transaction_number", length = 100)
    private String receiptGatewayTransactionNumber;
    @Column(name = "receipt_transaction_info", length = 250)
    private String receiptTransactionInfo;
    @Column(name = "receipt_bank_name", length = 100)
    private String receiptBankName;
    @Column(name = "receipt_created_at", insertable = false, updatable = false)
    private LocalDateTime receiptCreatedAt;
    @Column(name = "receipt_updated_at", insertable = false, updatable = false)
    private LocalDateTime receiptUpdatedAt;

    protected ReceiptModel() {
    }

    public ReceiptModel(UUID invoice, UUID account, EReceiptPaymentMethod method, BigDecimal amount, LocalDateTime date, String reference, String gateway, String info, String bank) {
        receiptInvoiceId = invoice;
        receiptCreatedByAccountId = account;
        receiptPaymentMethod = method;
        receiptAmount = amount;
        receiptPaymentDate = date;
        receiptTransactionReference = reference;
        receiptGatewayTransactionNumber = gateway;
        receiptTransactionInfo = info;
        receiptBankName = bank;
    }

    public UUID getReceiptId() {
        return receiptId;
    }

    public UUID getReceiptInvoiceId() {
        return receiptInvoiceId;
    }

    public UUID getReceiptCreatedByAccountId() {
        return receiptCreatedByAccountId;
    }

    public String getReceiptPaymentMethod() {
        return receiptPaymentMethod.toValue();
    }

    public BigDecimal getReceiptAmount() {
        return receiptAmount;
    }

    public LocalDateTime getReceiptPaymentDate() {
        return receiptPaymentDate;
    }

    public String getReceiptTransactionReference() {
        return receiptTransactionReference;
    }

    public String getReceiptGatewayTransactionNumber() {
        return receiptGatewayTransactionNumber;
    }

    public String getReceiptTransactionInfo() {
        return receiptTransactionInfo;
    }

    public String getReceiptBankName() {
        return receiptBankName;
    }

    public LocalDateTime getReceiptCreatedAt() {
        return receiptCreatedAt;
    }

    public LocalDateTime getReceiptUpdatedAt() {
        return receiptUpdatedAt;
    }

    public void update(LocalDateTime date, BigDecimal amount, String info) {
        receiptPaymentDate = date;
        receiptAmount = amount;
        receiptTransactionInfo = info;
    }

    public void updateOnlinePayment(
            UUID accountId,
            BigDecimal amount,
            LocalDateTime date,
            String reference,
            String gateway,
            String info,
            String bank) {
        receiptCreatedByAccountId = accountId;
        receiptPaymentMethod = EReceiptPaymentMethod.VN_PAY;
        receiptAmount = amount;
        receiptPaymentDate = date;
        receiptTransactionReference = reference;
        receiptGatewayTransactionNumber = gateway;
        receiptTransactionInfo = info;
        receiptBankName = bank;
    }
}
