package com.example.premise.model;

import com.example.shared.enums.EPremiseStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PremiseStatusConverterTest {

    private final PremiseStatusConverter converter = new PremiseStatusConverter();

    @Test
    void readsLowercaseAndLegacyPremiseStatuses() {
        assertEquals(EPremiseStatus.AVAILABLE, converter.convertToEntityAttribute("available"));
        assertEquals(EPremiseStatus.AVAILABLE, converter.convertToEntityAttribute("Available"));
    }

    @Test
    void writesPremiseStatusesAsLowercase() {
        assertEquals("available", converter.convertToDatabaseColumn(EPremiseStatus.AVAILABLE));
    }

    @Test
    void preservesLegacyPremiseStatusApiValues() {
        assertEquals("Available", EPremiseStatus.AVAILABLE.toValue());
    }
}
