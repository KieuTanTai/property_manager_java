package com.example.payment.utils;

import java.text.Normalizer;

public final class PaymentDescriptionHelper {
    private PaymentDescriptionHelper() {
    }

    public static String sanitize(String input) {
        if (input == null || input.isBlank()) return "";

        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        StringBuilder builder = new StringBuilder(normalized.length());
        normalized.codePoints().forEach(codePoint -> {
            int type = Character.getType(codePoint);
            if (type == Character.NON_SPACING_MARK) return;
            if (codePoint == 'đ') builder.append('d');
            else if (codePoint == 'Đ') builder.append('D');
            else if (Character.isLetterOrDigit(codePoint) || codePoint == ' ') {
                builder.appendCodePoint(codePoint);
            }
        });

        String result = Normalizer.normalize(builder, Normalizer.Form.NFC)
                .trim().replaceAll(" {2,}", " ");
        int end = result.offsetByCodePoints(0, Math.min(255, result.codePointCount(0, result.length())));
        return result.substring(0, end);
    }
}
