package com.example.contract.application;

import com.example.contract.model.EInvoiceStatus;
import com.example.contract.model.MonthlyInvoiceModel;
import com.example.contract.model.ReceiptModel;
import com.example.contract.repository.InvoiceRepository;
import com.example.contract.repository.ReceiptRepository;
import com.example.shared.enums.EReceiptPaymentMethod;
import com.example.shared.persistence.record.payment.RecordOnlinePaymentReceipt;
import org.springframework.context.ApplicationEventPublisher;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OnlinePaymentSettlementService {
    private final InvoiceRepository invoices;
    private final ReceiptRepository receipts;
    private final ApplicationEventPublisher events;

    public OnlinePaymentSettlementService(
            InvoiceRepository invoices,
            ReceiptRepository receipts,
            ApplicationEventPublisher events) {
        this.invoices = invoices;
        this.receipts = receipts;
        this.events = events;
    }

    @Transactional
    public boolean settle(RecordOnlinePaymentReceipt payment) {
        MonthlyInvoiceModel invoice = invoices.findByIdForUpdate(payment.invoiceId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment references an unknown invoice."));
        ReceiptModel existingReceipt = receipts.findByReceiptInvoiceId(invoice.getInvoiceId()).orElse(null);
        if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID && existingReceipt != null) return true;
        if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invoice is paid but has no receipt.");
        }
        if (invoice.getInvoiceTotalAmount() == null
                || invoice.getInvoiceTotalAmount().subtract(payment.amount()).abs()
                        .compareTo(java.math.BigDecimal.ONE) >= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment amount does not match invoice amount.");
        }

        OffsetDateTime paymentDate = payment.paymentDate().withOffsetSameInstant(ZoneOffset.UTC);
        invoice.update(
                invoice.getInvoiceContractId(),
                paymentDate.toLocalDateTime(),
                invoice.getInvoiceDueDate(),
                payment.amount(),
                EInvoiceStatus.PAID);
        invoice.resolveViolations();
        ReceiptModel receipt = existingReceipt;
        if (receipt == null) {
            receipt = new ReceiptModel(
                    payment.invoiceId(),
                    payment.accountId(),
                    EReceiptPaymentMethod.VN_PAY,
                    payment.amount(),
                    paymentDate.toLocalDateTime(),
                    payment.transactionReference(),
                    payment.gatewayTransactionNumber(),
                    payment.transactionInfo(),
                    payment.bankName());
        } else {
            // Older data can contain a receipt while its invoice is still UNPAID. Reuse the
            // invoice's unique receipt row and replace it with the verified VNPay settlement.
            receipt.updateOnlinePayment(
                    payment.accountId(),
                    payment.amount(),
                    paymentDate.toLocalDateTime(),
                    payment.transactionReference(),
                    payment.gatewayTransactionNumber(),
                    payment.transactionInfo(),
                    payment.bankName());
        }
        invoices.save(invoice);
        receipts.save(receipt);
        events.publishEvent(new InvoicePaymentSucceededEvent(
                payment.invoiceId(), payment.accountId(), payment.amount(), paymentDate,
                payment.transactionReference(), payment.gatewayTransactionNumber(),
                payment.transactionInfo(), payment.bankName()));
        return true;
    }

    public record InvoicePaymentSucceededEvent(
            java.util.UUID invoiceId,
            java.util.UUID accountId,
            java.math.BigDecimal amount,
            OffsetDateTime paymentDate,
            String transactionReference,
            String gatewayTransactionNumber,
            String transactionInfo,
            String bankName) {}
}
