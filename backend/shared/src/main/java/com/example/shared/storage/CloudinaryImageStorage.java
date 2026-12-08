package com.example.shared.storage;

import com.example.shared.configuration.CloudinaryProperties;
import com.example.shared.model.helper.ImageDataUriGuard;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Uploads image data URIs to Cloudinary and persists only their HTTPS URLs. */
public final class CloudinaryImageStorage {
    private static final Logger log = LoggerFactory.getLogger(CloudinaryImageStorage.class);

    private final RestClient client;
    private final CloudinaryProperties properties;

    public CloudinaryImageStorage(RestClient.Builder builder, CloudinaryProperties properties) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.client = builder.requestFactory(requestFactory).build();
        this.properties = properties;
    }

    public String store(String image, String category, int maxDecodedBytes, String parameterName) {
        String validated = ImageDataUriGuard.required(image, maxDecodedBytes, parameterName);
        if (isHttpsUrl(validated)) return validated;
        requireConfigured();

        String folder = folderFor(category);
        long timestamp = System.currentTimeMillis() / 1000;
        Map<String, String> signed = new TreeMap<>();
        signed.put("folder", folder);
        signed.put("timestamp", Long.toString(timestamp));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("file", validated);
        form.add("api_key", properties.getApiKey());
        form.add("timestamp", Long.toString(timestamp));
        form.add("folder", folder);
        form.add("signature", sign(signed, properties.getApiSecret()));

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = client.post()
                    .uri("https://api.cloudinary.com/v1_1/{cloudName}/image/upload", properties.getCloudName())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            Object secureUrl = response == null ? null : response.get("secure_url");
            if (!(secureUrl instanceof String url) || !isHttpsUrl(url)) {
                throw new IllegalStateException("Cloudinary did not return a secure image URL.");
            }
            deleteIfTransactionRollsBack(url);
            return url;
        } catch (org.springframework.web.client.RestClientResponseException exception) {
            log.error("Cloudinary upload failed with HTTP {}: {}", exception.getStatusCode().value(),
                    safeProviderMessage(exception.getResponseBodyAsString()));
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Cloudinary could not store the image.", exception);
        } catch (RestClientException exception) {
            log.error("Cloudinary upload request failed: {}", exception.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Cloudinary could not store the image.", exception);
        }
    }

    public String storeOptional(String image, String category, int maxDecodedBytes, String parameterName) {
        if (image == null || image.isBlank()) return image;
        return store(image, category, maxDecodedBytes, parameterName);
    }

    public String storeVideo(String video, String category, int maxDecodedBytes, String parameterName) {
        String validated = com.example.shared.model.helper.VideoDataUriGuard.required(video, maxDecodedBytes, parameterName);
        if (isHttpsUrl(validated)) return validated;
        requireConfigured();
        String folder = folderFor(category);
        long timestamp = System.currentTimeMillis() / 1000;
        Map<String, String> signed = new TreeMap<>();
        signed.put("folder", folder);
        signed.put("timestamp", Long.toString(timestamp));
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("file", validated);
        form.add("api_key", properties.getApiKey());
        form.add("timestamp", Long.toString(timestamp));
        form.add("folder", folder);
        form.add("signature", sign(signed, properties.getApiSecret()));
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = client.post()
                    .uri("https://api.cloudinary.com/v1_1/{cloudName}/video/upload", properties.getCloudName())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
            Object secureUrl = response == null ? null : response.get("secure_url");
            if (!(secureUrl instanceof String url) || !isHttpsUrl(url))
                throw new IllegalStateException("Cloudinary did not return a secure video URL.");
            deleteIfTransactionRollsBack(url);
            return url;
        } catch (org.springframework.web.client.RestClientResponseException exception) {
            log.error("Cloudinary video upload failed with HTTP {}: {}", exception.getStatusCode().value(),
                    safeProviderMessage(exception.getResponseBodyAsString()));
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary could not store the video.", exception);
        } catch (RestClientException exception) {
            log.error("Cloudinary video upload request failed: {}", exception.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Cloudinary could not store the video.", exception);
        }
    }

    public void deleteAfterCommit(String imageUrl) {
        String publicId = publicIdFromOwnedUrl(imageUrl);
        if (publicId == null) return;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    destroy(publicId);
                }
            });
        } else {
            destroy(publicId);
        }
    }

    private void deleteIfTransactionRollsBack(String imageUrl) {
        String publicId = publicIdFromOwnedUrl(imageUrl);
        if (publicId == null || !TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) destroy(publicId);
            }
        });
    }

    private void destroy(String publicId) {
        if (!isConfigured()) return;
        boolean video = publicId.startsWith("__video__/");
        if (video) publicId = publicId.substring("__video__/".length());
        long timestamp = System.currentTimeMillis() / 1000;
        Map<String, String> signed = new TreeMap<>();
        signed.put("public_id", publicId);
        signed.put("timestamp", Long.toString(timestamp));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("public_id", publicId);
        form.add("api_key", properties.getApiKey());
        form.add("timestamp", Long.toString(timestamp));
        form.add("signature", sign(signed, properties.getApiSecret()));
        try {
            client.post()
                    .uri("https://api.cloudinary.com/v1_1/{cloudName}/{resourceType}/destroy", properties.getCloudName(), video ? "video" : "image")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.warn("Cloudinary image cleanup failed for {}: {}", publicId, exception.getMessage());
        }
    }

    private String publicIdFromOwnedUrl(String imageUrl) {
        if (imageUrl == null || !isConfigured()) return null;
        try {
            URI uri = URI.create(imageUrl);
            if (!"res.cloudinary.com".equalsIgnoreCase(uri.getHost())) return null;
            boolean video = uri.getPath().contains("/video/upload/");
            String marker = "/" + properties.getCloudName() + "/" + (video ? "video" : "image") + "/upload/";
            int markerIndex = uri.getPath().indexOf(marker);
            if (markerIndex < 0) return null;
            String tail = uri.getPath().substring(markerIndex + marker.length());
            String[] segments = tail.split("/");
            int start = segments.length > 0 && segments[0].matches("v[0-9]+") ? 1 : 0;
            if (start >= segments.length) return null;
            StringBuilder id = new StringBuilder();
            for (int index = start; index < segments.length; index++) {
                if (id.length() > 0) id.append('/');
                id.append(segments[index]);
            }
            int extension = id.lastIndexOf(".");
            if (extension > id.lastIndexOf("/")) id.setLength(extension);
            String publicId = id.toString();
            return publicId.startsWith(trimSlashes(properties.getFolder()) + "/") ? (video ? "__video__/" : "") + publicId : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String folderFor(String category) {
        return trimSlashes(properties.getFolder()) + "/" + trimSlashes(category);
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Cloudinary image storage is not configured.");
        }
    }

    private boolean isConfigured() {
        return notBlank(properties.getCloudName()) && notBlank(properties.getApiKey())
                && notBlank(properties.getApiSecret()) && notBlank(properties.getFolder());
    }

    private static boolean isHttpsUrl(String value) {
        try {
            URI uri = URI.create(value);
            return uri.isAbsolute() && "https".equalsIgnoreCase(uri.getScheme());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static String sign(Map<String, String> values, String apiSecret) {
        String payload = values.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(java.util.stream.Collectors.joining("&")) + apiSecret;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-1 is not available.", exception);
        }
    }

    private String safeProviderMessage(String message) {
        if (message == null || message.isBlank()) return "<empty response>";
        String safe = message.replace(properties.getApiKey(), "[redacted-api-key]")
                .replace(properties.getApiSecret(), "[redacted-api-secret]");
        return safe.length() > 1000 ? safe.substring(0, 1000) : safe;
    }

    private static String trimSlashes(String value) {
        return value == null ? "" : value.replaceAll("^/+|/+$", "");
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
