package com.example.shared.model.helper;

import java.net.URI;
import java.util.Base64;
import java.util.Set;

public final class ImageDataUriGuard {

    public static final int AVATAR_MAX_ENCODED_CHARACTERS = 4 * ((200 * 1024 + 2) / 3) + 64;
    public static final int STANDARD_MAX_ENCODED_CHARACTERS = 4 * ((300 * 1024 + 2) / 3) + 64;
    private static final Set<String> SUPPORTED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private ImageDataUriGuard() {
    }

    public static String required(String value, int maxDecodedBytes, String parameterName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Image data is required: " + parameterName);
        }
        try {
            URI uri = URI.create(value);
            if (uri.isAbsolute() && "https".equalsIgnoreCase(uri.getScheme())) {
                return value;
            }
        } catch (IllegalArgumentException ignored) {
        }
        int comma = value.indexOf(',');
        if (comma < 0 || !value.substring(0, comma).toLowerCase().endsWith(";base64")) {
            throw new IllegalArgumentException("Image must be a Base64 data URI: " + parameterName);
        }
        if (value.length() > 4L * ((maxDecodedBytes + 2L) / 3L) + 64) {
            throw new IllegalArgumentException("Image data exceeds the encoded size limit.");
        }
        int semicolon = value.indexOf(';');
        String mediaType = semicolon > 5 ? value.substring(5, semicolon).toLowerCase() : "";
        if (!SUPPORTED_TYPES.contains(mediaType)) {
            throw new IllegalArgumentException("Image type must be JPEG, PNG, WebP, or GIF.");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(value.substring(comma + 1));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Image data is not valid Base64.", exception);
        }
        if (bytes.length == 0 || bytes.length > maxDecodedBytes) {
            throw new IllegalArgumentException("Image must be between 1 and " + maxDecodedBytes + " bytes after decoding.");
        }
        return value;
    }

    public static String optionalAvatar(String value, String parameterName) {
        return value == null || value.isBlank() ? value : required(value, 200 * 1024, parameterName);
    }
}
