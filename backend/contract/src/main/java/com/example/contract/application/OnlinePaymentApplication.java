package com.example.contract.application;

import com.example.contract.infrastructure.PaymentClient;
import com.example.contract.model.ContractModel;
import com.example.contract.model.EInvoiceStatus;
import com.example.contract.model.MonthlyInvoiceModel;
import com.example.contract.repository.ContractRepository;
import com.example.contract.repository.InvoiceRepository;
import com.example.shared.persistence.record.payment.RecordOnlinePaymentReceipt;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OnlinePaymentApplication {
    private final InvoiceRepository invoices;
    private final ContractRepository contracts;
    private final PaymentClient paymentClient;
    private final OnlinePaymentSettlementService settlementService;

    public OnlinePaymentApplication(
            InvoiceRepository invoices,
            ContractRepository contracts,
            PaymentClient paymentClient,
            OnlinePaymentSettlementService settlementService) {
        this.invoices = invoices;
        this.contracts = contracts;
        this.paymentClient = paymentClient;
        this.settlementService = settlementService;
    }

    public String createPaymentUrl(UUID invoiceId, UUID accountId, String clientIpAddress) {
        if (invoiceId == null || accountId == null
                || new UUID(0, 0).equals(invoiceId) || new UUID(0, 0).equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice id and account id are required.");
        }
        MonthlyInvoiceModel invoice = invoices.findById(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice was not found."));
        ContractModel contract = contracts.findById(invoice.getInvoiceContractId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice contract was not found."));
        if (!contract.getContractAccountId().equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the contract holder can pay this invoice.");
        }
        if (invoice.getInvoiceStatus() == EInvoiceStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invoice is already paid.");
        }
        if (invoice.getInvoiceTotalAmount() == null || invoice.getInvoiceTotalAmount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invoice does not have a payable amount.");
        }
        return paymentClient.createPaymentUrl(
                invoiceId, accountId, invoice.getInvoiceTotalAmount(), clientIpAddress);
    }

    public boolean completePayment(String txnRef) {
        if (txnRef == null || txnRef.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "VNPay transaction reference is required.");
        }
        RecordOnlinePaymentReceipt payment = null;
        for (int attempt = 0; attempt < 10 && payment == null; attempt++) {
            payment = paymentClient.getSuccessfulReceipt(txnRef);
            if (payment == null && attempt < 9) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for payment confirmation.", ex);
                }
            }
        }
        return payment != null && settlementService.settle(payment);
    }
}
