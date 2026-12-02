package com.example.shared.enums;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SnakeCaseEnum {

    private SnakeCaseEnum() {
    }

    public static String toSnakeCase(Enum<?> value) {
        return Pattern.compile("(?<=[a-z0-9])(?=[A-Z])").matcher(value.name()).replaceAll("_").toLowerCase(Locale.ROOT);
    }

    public static <E extends Enum<E>> E fromSnakeCase(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Enum value is required.");
        }
        String normalized = normalize(value);
        E[] values = type.getEnumConstants();
        var exact = Arrays.stream(values).filter(item -> normalize(item.name()).equalsIgnoreCase(normalized)).findFirst();
        if (exact.isPresent()) {
            return exact.get();
        }
        var matches = Arrays.stream(values).filter(item -> normalize(item.name()).toLowerCase(Locale.ROOT)
                .startsWith(normalized.toLowerCase(Locale.ROOT))).toList();
        if (matches.size() == 1) {
            return matches.getFirst();
        }
        throw new IllegalArgumentException("'" + value + "' does not match a " + type.getSimpleName() + " value.");
    }

    private static String normalize(String value) {
        return value.replaceAll("[^\\p{L}\\p{N}]", "");
    }
}
