package com.example.ticketandnotification.model;

import com.example.shared.enums.ENotificationType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
public class NotificationTypeConverter implements AttributeConverter<ENotificationType, String> {
    @Override
    public String convertToDatabaseColumn(ENotificationType type) {
        return type == null ? null : type.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public ENotificationType convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }

        for (ENotificationType type : ENotificationType.values()) {
            if (type.name().equalsIgnoreCase(value.trim())) {
                return type;
            }
        }

        throw new IllegalArgumentException("Invalid notification type: " + value);
    }
}
