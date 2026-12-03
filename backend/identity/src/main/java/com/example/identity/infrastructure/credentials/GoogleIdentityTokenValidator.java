package com.example.identity.infrastructure.credentials;

import com.example.identity.interfaces.credentials.GoogleIdentity;
import com.example.identity.interfaces.credentials.IGoogleIdentityTokenValidator;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

@Service
public class GoogleIdentityTokenValidator implements IGoogleIdentityTokenValidator {
    private final RestClient restClient;
    private final String clientId;

    public GoogleIdentityTokenValidator(
            @Value("${identity.google.client-id:${VITE_GOOGLE_CLIENT_ID:}}") String clientId) {
        var requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder()
                .baseUrl("https://oauth2.googleapis.com")
                .requestFactory(requestFactory)
                .build();
        this.clientId = clientId;
    }

    @Override
    public GoogleIdentity validate(String idToken) {
        if (clientId.isBlank()) {
            throw new IllegalStateException("Google client ID is not configured for Identity.");
        }
        if (idToken == null || idToken.isBlank()) {
            throw new SecurityException("Google credential is missing.");
        }

        JsonNode claims;
        try {
            claims = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/tokeninfo")
                            .queryParam("id_token", "{token}")
                            .build(idToken))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw new SecurityException("Google credential is invalid or expired.", exception);
        } catch (RestClientException exception) {
            throw new IllegalStateException("Google identity provider could not be reached.", exception);
        }
        return validateClaims(claims, clientId, Instant.now().getEpochSecond());
    }

    static GoogleIdentity validateClaims(JsonNode claims, String clientId, long nowEpochSeconds) {
        if (claims == null
                || !clientId.equals(text(claims.get("aud")))
                || !isValidIssuer(text(claims.get("iss")))
                || !isTrue(claims.get("email_verified"))
                || blank(text(claims.get("sub")))
                || blank(text(claims.get("email")))
                || expiration(claims.get("exp")) <= nowEpochSeconds) {
            throw new SecurityException("Google credential claims could not be validated.");
        }
        return new GoogleIdentity(text(claims.get("sub")), text(claims.get("email")).trim().toLowerCase(Locale.ROOT));
    }

    private static boolean isValidIssuer(String issuer) {
        return "accounts.google.com".equals(issuer) || "https://accounts.google.com".equals(issuer);
    }

    private static boolean isTrue(JsonNode value) {
        return value != null
                && (value.isBoolean() && value.asBoolean()
                || value.isString() && "true".equalsIgnoreCase(value.asText()));
    }

    private static long expiration(JsonNode value) {
        if (value == null || value.isNull()) {
            return Long.MIN_VALUE;
        }
        try {
            return value.isNumber() ? value.longValue() : Long.parseLong(value.asText());
        } catch (RuntimeException exception) {
            return Long.MIN_VALUE;
        }
    }

    private static String text(JsonNode value) {
        return value == null || !value.isString() ? null : value.asText();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
