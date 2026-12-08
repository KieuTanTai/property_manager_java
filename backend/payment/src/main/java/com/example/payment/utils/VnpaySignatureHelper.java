package com.example.payment.utils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.util.MultiValueMap;

public final class VnpaySignatureHelper {
    private VnpaySignatureHelper() {
    }

    public static boolean isValid(MultiValueMap<String, String> query, String hashSecret) {
        String suppliedHash = query.getFirst("vnp_SecureHash");
        if (hashSecret == null || hashSecret.isBlank() || suppliedHash == null || suppliedHash.isBlank()) {
            return false;
        }
        try {
            String expectedHash = sign(parametersToSign(query), hashSecret);
            return MessageDigest.isEqual(
                    expectedHash.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII),
                    suppliedHash.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public static String sign(Map<String, String> parameters, String hashSecret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(hashSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] digest = mac.doFinal(canonicalQuery(parameters).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withUpperCase().formatHex(digest);
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Could not sign VNPAY request.", ex);
        }
    }

    public static String canonicalQuery(Map<String, String> parameters) {
        return new TreeMap<>(parameters).entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
    }

    private static Map<String, String> parametersToSign(MultiValueMap<String, String> query) {
        Map<String, String> sorted = new TreeMap<>();
        query.forEach((key, values) -> {
            if (key == null || !key.startsWith("vnp_")
                    || key.equals("vnp_SecureHash") || key.equals("vnp_SecureHashType")
                    || values == null || values.isEmpty()) return;
            String value = values.get(0);
            if (value != null && !value.isEmpty()) sorted.put(key, value);
        });
        return sorted;
    }

    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
