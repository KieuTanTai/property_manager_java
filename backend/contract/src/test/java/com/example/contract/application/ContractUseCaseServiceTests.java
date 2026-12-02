package com.example.contract.application;

import com.example.contract.model.*;
import com.example.contract.repository.*;
import com.example.shared.enums.EReceiptPaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ContractUseCaseServiceTests {

    private ContractRepository contracts;
    private InvoiceRepository invoices;
    private InvoiceDetailRepository details;
    private ReceiptRepository receipts;
    private ViolationRepository violations;
    private ContractUseCaseService useCases;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractRepository.class);
        invoices = mock(InvoiceRepository.class);
        details = mock(InvoiceDetailRepository.class);
        receipts = mock(ReceiptRepository.class);
        violations = mock(ViolationRepository.class);
        useCases = new ContractUseCaseService(contracts, invoices, details, receipts, violations);
    }

    @Test
    void receiptCannotBeAddedToAnUnpaidInvoice() {
        UUID invoiceId = UUID.randomUUID();
        MonthlyInvoiceModel invoice = invoice(invoiceId, EInvoiceStatus.UNPAID);
        when(invoices.findById(invoiceId)).thenReturn(Optional.of(invoice));

        ReceiptModel receipt = new ReceiptModel(
                invoiceId, UUID.randomUUID(), EReceiptPaymentMethod.CASH, BigDecimal.TEN,
                LocalDateTime.now(), null, null, null, null);

        assertThrows(ResponseStatusException.class, () -> useCases.addReceipt(receipt));
        verify(receipts, never()).save(any());
        verify(invoices, never()).save(any());
    }

    @Test
    void addingReceiptSynchronizesPaidInvoicePaymentDate() {
        UUID invoiceId = UUID.randomUUID();
        MonthlyInvoiceModel invoice = invoice(invoiceId, EInvoiceStatus.PAID);
        when(invoices.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(receipts.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        LocalDateTime paymentDate = LocalDateTime.now().minusHours(1);
        ReceiptModel receipt = new ReceiptModel(
                invoiceId, UUID.randomUUID(), EReceiptPaymentMethod.CASH, BigDecimal.TEN,
                paymentDate, null, null, null, null);

        assertSame(receipt, useCases.addReceipt(receipt));

        assertEquals(paymentDate, invoice.getInvoicePaymentDate());
        verify(invoices).save(invoice);
    }

    @Test
    void resolvedViolationCannotBeCreated() {
        UUID contractId = UUID.randomUUID();
        when(contracts.existsById(contractId)).thenReturn(true);
        ContractViolationModel violation = new ContractViolationModel(
                contractId, "Noise", BigDecimal.ONE, LocalDateTime.now(), LocalDateTime.now().plusDays(1));
        violation.update(contractId, "Noise", BigDecimal.ONE,
                LocalDateTime.now(), LocalDateTime.now().plusDays(1), true);

        assertThrows(ResponseStatusException.class, () -> useCases.addViolation(violation));
        verify(violations, never()).save(any());
    }

    @Test
    void invoiceWithDueDateBeforePaymentDateIsRejectedBeforePersistence() {
        UUID invoiceId = UUID.randomUUID();
        LocalDateTime paymentDate = LocalDateTime.now();
        MonthlyInvoiceModel invoice = new MonthlyInvoiceModel(
                invoiceId, UUID.randomUUID(), paymentDate, paymentDate.minusDays(1),
                BigDecimal.TEN, EInvoiceStatus.UNPAID);

        assertThrows(ResponseStatusException.class, () -> useCases.addInvoice(invoice, java.util.List.of()));
        verify(invoices, never()).save(any());
    }

    private MonthlyInvoiceModel invoice(UUID invoiceId, EInvoiceStatus status) {
        LocalDateTime now = LocalDateTime.now();
        return new MonthlyInvoiceModel(invoiceId, UUID.randomUUID(), now, now.plusDays(30), BigDecimal.TEN, status);
    }
}
