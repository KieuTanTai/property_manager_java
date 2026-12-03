package com.example.premise.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.premise.model.PremiseModel;
import com.example.shared.enums.EPremiseStatus;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PremiseRecordsTest {
    @Test
    void omittedPremiseStatusUsesTheDotNetEnumDefault() {
        PremiseRecords.PremiseRequest request = new PremiseRecords.PremiseRequest(
                "Shop", UUID.randomUUID(), null, 1, 0, "20", null, null);

        assertEquals("Reserved", request.premiseStatus());
        assertEquals(BigDecimal.ZERO, request.premiseBasePrice());
    }

    @Test
    void premiseResponseIncludesBasePrice() {
        PremiseModel premise = new PremiseModel("Shop", UUID.randomUUID(), EPremiseStatus.PENDING,
                1, 0, "20", null, new BigDecimal("125.50"));

        assertEquals(new BigDecimal("125.50"), PremiseRecords.PremiseResponse.from(premise).premiseBasePrice());
    }
}
