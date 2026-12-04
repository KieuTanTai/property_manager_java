package com.example.premise.presentation;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.premise.application.usecase.BusinessTypeUseCase;
import com.example.premise.application.usecase.PremiseUseCase;
import com.example.premise.presentation.controller.PremiseController;
import com.example.shared.enums.EPremiseStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PremiseRentalSyncControllerTest {
    @Mock
    private PremiseUseCase service;

    @Mock
    private BusinessTypeUseCase businessTypeService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new PremiseController(service, businessTypeService, "test-key"))
                .setControllerAdvice(new PremiseExceptionHandler())
                .build();
    }

    @Test
    void postAssignmentAcceptsContractAndPremiseIdsAndReturnsTotalBasePrice() throws Exception {
        UUID contractId = UUID.randomUUID();
        UUID premiseId = UUID.randomUUID();
        when(service.assignContractPremises(contractId, List.of(premiseId)))
                .thenReturn(new BigDecimal("125.50"));

        mvc.perform(post("/api/Premise/rental-sync")
                        .header("X-Internal-Api-Key", "test-key")
                        .contentType("application/json")
                        .content("""
                                {"contractId":"%s","premiseIds":["%s"]}
                                """.formatted(contractId, premiseId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBasePrice").value(125.50));
    }

    @Test
    void putStatusRequiresInternalKeyAndSynchronizesLinkedPremises() throws Exception {
        UUID contractId = UUID.randomUUID();

        mvc.perform(put("/api/Premise/rental-sync/{contractId}/Rented", contractId)
                        .header("X-Internal-Api-Key", "test-key"))
                .andExpect(status().isNoContent());

        verify(service).setContractPremisesStatus(contractId, EPremiseStatus.RENTED);
    }

    @Test
    void rentalSyncRejectsMissingInternalApiKey() throws Exception {
        mvc.perform(post("/api/Premise/rental-sync")
                        .contentType("application/json")
                        .content("""
                                {"contractId":"%s","premiseIds":["%s"]}
                                """.formatted(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }
}
