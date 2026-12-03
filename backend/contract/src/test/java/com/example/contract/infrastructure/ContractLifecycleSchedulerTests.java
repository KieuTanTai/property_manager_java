package com.example.contract.infrastructure;

import com.example.contract.application.PremiseSynchronizer;
import com.example.contract.model.ContractModel;
import com.example.contract.model.EContractStatus;
import com.example.contract.repository.ContractRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ContractLifecycleSchedulerTests {

    @Test
    void expiresDueSignedContractsAndReleasesTheirPremises() {
        UUID contractId = UUID.randomUUID();
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, LocalDateTime.now().minusMinutes(1));
        ReflectionTestUtils.setField(contract, "contractId", contractId);
        ReflectionTestUtils.setField(contract, "contractStatus", EContractStatus.SIGNED);

        ContractRepository contracts = mock(ContractRepository.class);
        PremiseSynchronizer sync = mock(PremiseSynchronizer.class);
        when(contracts.findByContractStatusAndContractPremiseReturnDateLessThanEqual(
                eq(EContractStatus.SIGNED), any())).thenReturn(List.of(contract));
        when(contracts.findByContractStatusIn(List.of(EContractStatus.EXPIRED, EContractStatus.TERMINATED)))
                .thenReturn(List.of(contract));

        new ContractLifecycleScheduler(contracts, sync).process();

        assertEquals(EContractStatus.EXPIRED, contract.getContractStatus());
        assertEquals(contract.getContractPremiseReturnDate(), contract.getContractTerminationDate());
        verify(contracts).flush();
        verify(sync).releasePremises(contractId);
    }
}
