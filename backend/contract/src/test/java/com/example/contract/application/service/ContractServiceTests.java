package com.example.contract.application.service;

import com.example.contract.model.*;
import com.example.contract.repository.*;
import com.example.shared.enums.EReceiptPaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ContractServiceTests {

    private ContractRepository contracts;
    private InvoiceRepository invoices;
    private ReceiptRepository receipts;
    private ViolationRepository violations;
    private InvoiceViolationRepository invoiceViolations;
    private ContractService useCases;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractRepository.class);
        invoices = mock(InvoiceRepository.class);
        InvoiceDetailRepository details = mock(InvoiceDetailRepository.class);
        receipts = mock(ReceiptRepository.class);
        violations = mock(ViolationRepository.class);
        invoiceViolations = mock(InvoiceViolationRepository.class);
        useCases = new ContractService(contracts, invoices, details, receipts, violations, invoiceViolations);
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
        violation.setViolationIsResolved(true);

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

    @Test
    void newInvoiceIncludesUnbilledViolationAmounts() {
        MonthlyInvoiceModel invoice = invoice(UUID.randomUUID(), EInvoiceStatus.UNPAID);
        UUID contractId = invoice.getInvoiceContractId();
        ContractViolationModel violation = violation(contractId, new BigDecimal("25.00"));
        InvoiceDetailModel detail = new InvoiceDetailModel(invoice.getInvoiceId(), UUID.randomUUID(),
                new BigDecimal("100.00"), null, null, null);
        when(contracts.existsById(contractId)).thenReturn(true);
        when(violations.findUnbilledForContractForUpdate(contractId)).thenReturn(List.of(violation));
        when(invoices.save(invoice)).thenReturn(invoice);

        MonthlyInvoiceModel saved = useCases.addInvoice(invoice, List.of(detail));

        assertEquals(new BigDecimal("125.00"), saved.getInvoiceTotalAmount());
        assertEquals(new BigDecimal("25.00"), saved.getInvoiceViolationTotalAmount());
        assertSame(violation, saved.getInvoiceViolations().getFirst().getViolation());
        assertFalse(violation.isViolationIsResolved());
    }

    @Test
    void editingAndDeletingViolationRecalculatesItsInvoice() {
        UUID violationId = UUID.randomUUID();
        MonthlyInvoiceModel invoice = invoice(UUID.randomUUID(), EInvoiceStatus.UNPAID);
        UUID contractId = invoice.getInvoiceContractId();
        ContractViolationModel violation = violation(contractId, new BigDecimal("25.00"));
        invoice.addViolation(violation);
        invoice.setInvoiceTotalAmount(new BigDecimal("125.00"));
        when(contracts.existsById(contractId)).thenReturn(true);
        when(violations.findByIdForUpdate(violationId)).thenReturn(Optional.of(violation));
        when(invoiceViolations.findInvoiceIdByViolationId(violationId)).thenReturn(Optional.of(invoice.getInvoiceId()));
        when(invoices.findByIdForUpdate(invoice.getInvoiceId())).thenReturn(Optional.of(invoice));

        useCases.updateViolation(violationId, contractId, "Noise", new BigDecimal("32.125"), null, null);

        assertEquals(new BigDecimal("32.13"), invoice.getInvoiceViolations().getFirst().getAmount());
        assertEquals(new BigDecimal("132.13"), invoice.getInvoiceTotalAmount());

        useCases.deleteViolation(violationId);

        assertTrue(violation.isViolationIsDeleted());
        assertEquals(0, invoice.getInvoiceViolations().getFirst().getAmount().signum());
        assertEquals(0, invoice.getInvoiceViolationTotalAmount().signum());
        assertEquals(new BigDecimal("100.00"), invoice.getInvoiceTotalAmount());
    }

    @Test
    void markingInvoicePaidResolvesItsViolationsAndPreservesPenaltyTotal() {
        MonthlyInvoiceModel invoice = invoice(UUID.randomUUID(), EInvoiceStatus.UNPAID);
        UUID contractId = invoice.getInvoiceContractId();
        ContractViolationModel violation = violation(contractId, new BigDecimal("25.00"));
        invoice.addViolation(violation);
        invoice.setInvoiceTotalAmount(new BigDecimal("125.00"));
        when(invoices.findByIdForUpdate(invoice.getInvoiceId())).thenReturn(Optional.of(invoice));
        when(contracts.existsById(contractId)).thenReturn(true);

        useCases.updateInvoice(invoice.getInvoiceId(), contractId, invoice.getInvoicePaymentDate(),
                invoice.getInvoiceDueDate(), null, EInvoiceStatus.PAID, null);

        assertTrue(violation.isViolationIsResolved());
        assertEquals(new BigDecimal("25.00"), invoice.getInvoiceViolationTotalAmount());
        assertEquals(new BigDecimal("125.00"), invoice.getInvoiceTotalAmount());
    }

    private ContractViolationModel violation(UUID contractId, BigDecimal amount) {
        LocalDateTime date = LocalDateTime.now();
        return new ContractViolationModel(contractId, "Noise", amount, date, date.plusDays(7));
    }

    private MonthlyInvoiceModel invoice(UUID invoiceId, EInvoiceStatus status) {
        LocalDateTime now = LocalDateTime.now();
        return new MonthlyInvoiceModel(invoiceId, UUID.randomUUID(), now, now.plusDays(30), BigDecimal.TEN, status);
    }
}
