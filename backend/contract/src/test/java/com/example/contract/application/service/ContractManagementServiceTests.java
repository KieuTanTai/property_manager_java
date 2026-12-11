package com.example.contract.application.service;

import com.example.contract.application.ConsultationEmailSender;
import com.example.contract.application.PremiseSynchronizer;
import com.example.contract.application.usecase.ContractUseCase;
import com.example.contract.model.ContractModel;
import com.example.contract.model.EContractStatus;
import com.example.contract.model.RegulationModel;
import com.example.contract.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContractManagementServiceTests {

    private ContractRepository contracts;
    private RegulationRepository regulations;
    private ConsultationEmailSender emailSender;
    private PremiseSynchronizer premiseSynchronizer;
    private ContractManagementService service;

    @BeforeEach
    void setUp() {
        contracts = mock(ContractRepository.class);
        regulations = mock(RegulationRepository.class);
        emailSender = mock(ConsultationEmailSender.class);
        premiseSynchronizer = mock(PremiseSynchronizer.class);
        service = new ContractManagementService(
                contracts,
                regulations,
                mock(ViolationRepository.class),
                mock(InvoiceRepository.class),
                mock(InvoiceDetailRepository.class),
                mock(ReceiptRepository.class),
                mock(ContactInfoRepository.class),
                mock(ContractUseCase.class),
                emailSender,
                premiseSynchronizer);
    }

    @Test
    void updatingWithEmptyRegulationIdsClearsExistingRegulations() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        contract.setContractRegulations(List.of(
                new RegulationModel("Quiet hours", null, BigDecimal.ONE, true)));
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);
        when(regulations.findAll()).thenReturn(List.of(
                new RegulationModel("Default rule", null, BigDecimal.ONE, true)));

        service.updateContract(
                contractId,
                contract.getContractAccountId(),
                contract.getContractDeposit(),
                contract.getContractRentalPrice(),
                LocalDateTime.now().plusDays(20),
                EContractStatus.PENDING_APPROVAL,
                null,
                List.of());

        assertTrue(contract.getContractRegulations().isEmpty());
        verify(regulations, never()).findAll();
    }

    @Test
    void invalidPageSizeIsRejectedBeforeQueryingRepository() {
        assertThrows(
                ResponseStatusException.class,
                () -> service.getContracts(null, 101, null));
        verifyNoInteractions(contracts);
    }

    @Test
    void creatingContractAssignsPremisesAndUsesTheirTotalRentalPrice() {
        UUID contractId = UUID.randomUUID();
        UUID premiseId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.ONE, LocalDateTime.now().plusDays(10));
        ReflectionTestUtils.setField(contract, "contractId", contractId);
        when(contracts.save(contract)).thenReturn(contract);
        when(regulations.findAll()).thenReturn(List.of());
        when(premiseSynchronizer.assignPremises(contractId, List.of(premiseId)))
                .thenReturn(new BigDecimal("125.50"));

        ContractModel created = service.createContract(contract, null, List.of(premiseId));

        assertSame(contract, created);
        assertEquals(new BigDecimal("125.50"), created.getContractRentalPrice());
        verify(contracts, times(3)).save(contract);
    }

    @Test
    void creatingContractRequiresPremisesBeforeSaving() {
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createContract(contract, null, null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(contracts, never()).save(any(ContractModel.class));
        verifyNoInteractions(premiseSynchronizer);
    }

    @Test
    void cancelingPendingContractKeepsTermsAndSynchronizesPremises() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);

        service.updateContract(
                contractId,
                contract.getContractAccountId(),
                contract.getContractDeposit(),
                contract.getContractRentalPrice(),
                contract.getContractPremiseReturnDate(),
                EContractStatus.CANCELED,
                null,
                null);

        assertEquals(EContractStatus.CANCELED, contract.getContractStatus());
        verify(premiseSynchronizer).setPremisesStatus(contractId, "Available");
    }

    @Test
    void updateRejectsChangingContractAccount() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateContract(
                        contractId,
                        UUID.randomUUID(),
                        contract.getContractDeposit(),
                        contract.getContractRentalPrice(),
                        contract.getContractPremiseReturnDate(),
                        EContractStatus.PENDING_APPROVAL,
                        null,
                        null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(contracts, never()).save(any(ContractModel.class));
    }

    @Test
    void cancelingContractCannotChangeItsTerms() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateContract(
                        contractId,
                        contract.getContractAccountId(),
                        BigDecimal.valueOf(20),
                        contract.getContractRentalPrice(),
                        contract.getContractPremiseReturnDate(),
                        EContractStatus.CANCELED,
                        null,
                        null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(contracts, never()).save(any(ContractModel.class));
    }

    @Test
    void signedContractCanExpireOnlyAfterItsReturnDate() {
        UUID contractId = UUID.randomUUID();
        LocalDateTime returnDate = LocalDateTime.now().minusDays(2);
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, returnDate);
        ReflectionTestUtils.setField(contract, "contractStatus", EContractStatus.SIGNED);
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);

        service.updateContract(
                contractId,
                contract.getContractAccountId(),
                contract.getContractDeposit(),
                contract.getContractRentalPrice(),
                returnDate,
                EContractStatus.EXPIRED,
                returnDate,
                null);

        assertEquals(EContractStatus.EXPIRED, contract.getContractStatus());
        verify(premiseSynchronizer).setPremisesStatus(contractId, "Available");
    }

    @Test
    void signedContractCanChangeStatusWhenTerminationDateIsStale() {
        UUID contractId = UUID.randomUUID();
        LocalDateTime returnDate = LocalDateTime.now(ZoneOffset.UTC).plusDays(10);
        LocalDateTime terminationDate = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1);
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, returnDate);
        ReflectionTestUtils.setField(contract, "contractStatus", EContractStatus.SIGNED);
        ReflectionTestUtils.setField(contract, "contractTerminationDate", terminationDate);
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);

        service.updateContract(
                contractId,
                contract.getContractAccountId(),
                contract.getContractDeposit(),
                contract.getContractRentalPrice(),
                returnDate,
                EContractStatus.TERMINATED,
                terminationDate,
                null);

        assertEquals(EContractStatus.TERMINATED, contract.getContractStatus());
        assertEquals(terminationDate, contract.getContractTerminationDate());
        verify(premiseSynchronizer).setPremisesStatus(contractId, "Available");
    }

    @Test
    void retryingTerminationAfterPremiseSyncFailureCompletesStatusUpdate() {
        UUID contractId = UUID.randomUUID();
        LocalDateTime returnDate = LocalDateTime.now(ZoneOffset.UTC).plusDays(10);
        LocalDateTime terminationDate = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1);
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, returnDate);
        ReflectionTestUtils.setField(contract, "contractStatus", EContractStatus.SIGNED);
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);
        doThrow(new IllegalStateException("Premise service unavailable"))
                .doNothing()
                .when(premiseSynchronizer).setPremisesStatus(contractId, "Available");

        ResponseStatusException firstAttempt = assertThrows(
                ResponseStatusException.class,
                () -> service.updateContract(
                        contractId,
                        contract.getContractAccountId(),
                        contract.getContractDeposit(),
                        contract.getContractRentalPrice(),
                        returnDate,
                        EContractStatus.TERMINATED,
                        terminationDate,
                        null));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, firstAttempt.getStatusCode());

        ContractModel retried = service.updateContract(
                contractId,
                contract.getContractAccountId(),
                contract.getContractDeposit(),
                contract.getContractRentalPrice(),
                returnDate,
                EContractStatus.TERMINATED,
                terminationDate,
                null);

        assertSame(contract, retried);
        assertEquals(EContractStatus.TERMINATED, retried.getContractStatus());
        verify(premiseSynchronizer, times(2)).setPremisesStatus(contractId, "Available");
    }

    @Test
    void endedContractCannotChangeStatus() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        ReflectionTestUtils.setField(contract, "contractStatus", EContractStatus.CANCELED);
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateContract(
                        contractId,
                        contract.getContractAccountId(),
                        contract.getContractDeposit(),
                        contract.getContractRentalPrice(),
                        contract.getContractPremiseReturnDate(),
                        EContractStatus.PENDING_APPROVAL,
                        null,
                        null));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(contracts, never()).save(any(ContractModel.class));
    }

    @Test
    void changingContractStatusSynchronizesPremiseStatus() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);

        service.updateContract(
                contractId,
                contract.getContractAccountId(),
                contract.getContractDeposit(),
                contract.getContractRentalPrice(),
                contract.getContractPremiseReturnDate(),
                EContractStatus.PENDING_SIGNATURE,
                null,
                null);

        verify(premiseSynchronizer).setPremisesStatus(contractId, "Pending");
    }

    @Test
    void premiseSyncFailureReportsServiceUnavailableAfterSavingTermination() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().plusDays(10));
        when(contracts.findById(contractId)).thenReturn(Optional.of(contract));
        when(contracts.save(contract)).thenReturn(contract);
        doThrow(new IllegalStateException("Premise service unavailable"))
                .when(premiseSynchronizer).releasePremises(contractId);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.terminateContract(contractId, LocalDateTime.now().plusDays(1)));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        InOrder inOrder = inOrder(contracts, premiseSynchronizer);
        inOrder.verify(contracts).save(contract);
        inOrder.verify(premiseSynchronizer).releasePremises(contractId);
    }

    @Test
    void consultationSanitizesNameAndProvidesFallbackValues() {
        when(emailSender.send(anyString(), anyString(), anyString())).thenReturn("support@example.com");

        String recipient = service.sendConsultation(
                "A\r\nB", " 0123 ", " customer@example.com ", " ",
                " ");

        assertEquals("support@example.com", recipient);
        verify(emailSender).send(
                "customer@example.com",
                "Yêu cầu tư vấn mặt bằng - A  B",
                "Yêu cầu tư vấn mới từ website ManagerSpace\n\nHọ tên: A  B"
                        + "\nSố điện thoại: 0123"
                        + "\nEmail: customer@example.com"
                        + "\nMặt bằng quan tâm: Chưa chọn"
                        + "\nNội dung: Vui lòng liên hệ tư vấn.");
    }
}
