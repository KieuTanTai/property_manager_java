package com.example.shared.model.helper;

import java.net.URI;
import java.util.Base64;
import java.util.Set;

public final class VideoDataUriGuard {
    private static final Set<String> TYPES = Set.of("video/mp4", "video/webm", "video/quicktime");
    private VideoDataUriGuard() { }

    public static String required(String value, int maxBytes, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Video data is required: " + name);
        try {
            URI uri = URI.create(value);
            if (uri.isAbsolute() && "https".equalsIgnoreCase(uri.getScheme())) return value;
        } catch (IllegalArgumentException ignored) { }
        int comma = value.indexOf(',');
        if (comma < 0 || !value.substring(0, comma).toLowerCase().endsWith(";base64"))
            throw new IllegalArgumentException("Video must be a Base64 data URI: " + name);
        if (value.length() > 4L * ((maxBytes + 2L) / 3L) + 64) throw new IllegalArgumentException("Video exceeds the 25 MB limit.");
        int semicolon = value.indexOf(';');
        String type = semicolon > 5 ? value.substring(5, semicolon).toLowerCase() : "";
        if (!TYPES.contains(type)) throw new IllegalArgumentException("Video type must be MP4, WebM, or QuickTime.");
        try {
            int length = Base64.getDecoder().decode(value.substring(comma + 1)).length;
            if (length == 0 || length > maxBytes) throw new IllegalArgumentException("Video exceeds the 25 MB limit.");
        } catch (IllegalArgumentException exception) {
            if (exception.getMessage() != null && exception.getMessage().contains("25 MB")) throw exception;
            throw new IllegalArgumentException("Video data is not valid Base64.", exception);
        }
        return value;
    }
}
