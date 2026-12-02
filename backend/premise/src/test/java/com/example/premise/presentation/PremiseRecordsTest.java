package com.example.premise.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PremiseRecordsTest {
    @Test
    void omittedPremiseStatusUsesTheDotNetEnumDefault() {
        PremiseRecords.PremiseRequest request = new PremiseRecords.PremiseRequest(
                "Shop", UUID.randomUUID(), null, 1, 0, "20", null);

        assertEquals("Reserved", request.premiseStatus());
    }
}
