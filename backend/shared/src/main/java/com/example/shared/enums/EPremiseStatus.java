package com.example.shared.enums;

import java.util.Locale;

public enum EPremiseStatus {
    RESERVED,
    PENDING,
    RENTED,
    AVAILABLE,
    MAINTENANCE,
    DELETED;

    public static EPremiseStatus fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Premise status is required.");
        }

        for (EPremiseStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid premise status: " + value);
    }

    public String toValue() {
        String normalized = name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
    }
}
