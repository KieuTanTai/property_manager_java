package com.example.ticketandnotification.model;

import com.example.shared.enums.ETicketType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
public class TicketTypeConverter implements AttributeConverter<ETicketType, String> {
    @Override
    public String convertToDatabaseColumn(ETicketType type) {
        return type == null ? null : type.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public ETicketType convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }

        for (ETicketType type : ETicketType.values()) {
            if (type.name().equalsIgnoreCase(value.trim())) {
                return type;
            }
        }

        throw new IllegalArgumentException("Invalid ticket type: " + value);
    }
}
