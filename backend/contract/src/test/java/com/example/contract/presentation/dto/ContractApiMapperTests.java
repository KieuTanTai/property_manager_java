package com.example.contract.presentation.dto;

import com.example.contract.model.ContractModel;
import com.fasterxml.jackson.annotation.JsonAlias;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ContractApiMapperTests {

    @Test
    void contractResponseKeepsPublicFieldNamesAndHonorsNavigationFlags() {
        ContractModel contract = new ContractModel(
                UUID.randomUUID(), BigDecimal.TEN, BigDecimal.ONE, LocalDateTime.now().plusDays(1));

        ContractDto dto = ContractApiMapper.from(contract, false, false);

        assertTrue(hasComponent(ContractDto.class, "contractAccountId"));
        assertTrue(hasComponent(ContractDto.class, "contractRentalPrice"));
        assertFalse(hasComponent(ContractDto.class, "accountId"));
        assertEquals("PendingApproval", dto.contractStatus());
        assertNull(dto.contractViolations());
        assertNull(dto.contractInvoices());
        assertNotNull(dto.contractRegulations());
    }

    @Test
    void requestDtosAcceptCommittedDotNetJsonFieldNamesAsAliases() {
        assertAlias(ContactRequest.class, "email", "contactInfoEmail");
        assertAlias(ContactRequest.class, "phone", "contactInfoPhone");
        assertAlias(RegulationRequest.class, "name", "regulationName");
        assertAlias(ViolationRequest.class, "content", "violationContent");
        assertAlias(ViolationRequest.class, "resolved", "violationIsResolved");
    }

    private boolean hasComponent(Class<?> type, String name) {
        return Arrays.stream(type.getRecordComponents()).anyMatch(component -> component.getName().equals(name));
    }

    private void assertAlias(Class<?> type, String componentName, String alias) {
        var component = Arrays.stream(type.getRecordComponents())
                .filter(candidate -> candidate.getName().equals(componentName))
                .findFirst()
                .orElseThrow();
        JsonAlias aliases;
        try {
            aliases = type.getDeclaredField(componentName).getAnnotation(JsonAlias.class);
        } catch (NoSuchFieldException exception) {
            throw new AssertionError(exception);
        }
        assertNotNull(aliases);
        assertTrue(Arrays.asList(aliases.value()).contains(alias));
    }
}
