package com.example.shared.model.helper;

import java.util.Objects;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public final class ModelFieldGuard {

    public static final String PREMISE_AREA_PATTERN = "^[0-9]+(?:\\.[0-9]+)?$";

    private ModelFieldGuard() {
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        return Objects.requireNonNull(value, fieldName + " must not be null");
    }

    public static String requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }

    public static String required(String value, int maxLength, String fieldName) {
        String normalized = requireNotBlank(value, fieldName).trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " cannot exceed " + maxLength + " characters");
        }
        return normalized;
    }

    public static boolean validateIds(java.util.UUID id, java.util.List<java.util.UUID> ids) {
        return id != null && !id.equals(new UUID(0, 0)) && ids != null && !ids.isEmpty()
                && ids.stream().allMatch(value -> value != null && !value.equals(new UUID(0, 0)));
    }

    public static String numericArea(String value, String fieldName) {
        String normalized = required(value, 10, fieldName);
        if (!Pattern.matches(PREMISE_AREA_PATTERN, normalized)) {
            throw new IllegalArgumentException("Premise area must contain only digits and an optional decimal point.");
        }
        return normalized;
    }
}
