package com.example.premise.model;

import com.example.shared.enums.EPremiseStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
public class PremiseStatusConverter implements AttributeConverter<EPremiseStatus, String> {

    @Override
    public String convertToDatabaseColumn(EPremiseStatus status) {
        return status == null ? null : status.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public EPremiseStatus convertToEntityAttribute(String value) {
        return value == null ? null : EPremiseStatus.fromValue(value);
    }
}
