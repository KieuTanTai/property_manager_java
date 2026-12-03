package com.example.identity.security;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class AuthenticatedGatewayRequest {
    private final String internalGatewayKey;
    private final ObjectMapper objectMapper;

    public AuthenticatedGatewayRequest(
            @Value("${identity.internal-gateway-key:}") String internalGatewayKey,
            ObjectMapper objectMapper) {
        this.internalGatewayKey = internalGatewayKey;
        this.objectMapper = objectMapper;
    }

    public Optional<Identity> resolve(HttpServletRequest request) {
        String suppliedKey = request.getHeader("X-Internal-Gateway-Key");
        UUID accountId;
        if (internalGatewayKey.isBlank() || suppliedKey == null || suppliedKey.isBlank()
                || !MessageDigest.isEqual(
                        internalGatewayKey.getBytes(StandardCharsets.UTF_8),
                        suppliedKey.getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }
        try {
            accountId = UUID.fromString(request.getHeader("X-Authenticated-Account-Id"));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return Optional.empty();
        }
        String[] parts = authorization.substring(7).trim().split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }
        try {
            JsonNode payload = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            UUID subject = UUID.fromString(payload.path("sub").asText());
            if (!accountId.equals(subject)) {
                return Optional.empty();
            }
            return Optional.of(new Identity(accountId, claimValues(payload.get("roles")),
                    claimValues(payload.get("permissions"))));
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private static Set<String> claimValues(JsonNode claim) {
        Set<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (claim == null || claim.isNull()) {
            return Collections.unmodifiableSet(values);
        }
        if (claim.isString()) {
            addValue(values, claim.asText());
        } else if (claim.isArray()) {
            for (JsonNode value : claim) {
                if (!value.isString()) {
                    throw new IllegalArgumentException("Invalid JWT claim value.");
                }
                addValue(values, value.asText());
            }
        } else {
            throw new IllegalArgumentException("Invalid JWT claim value.");
        }
        return Collections.unmodifiableSet(values);
    }

    private static void addValue(Set<String> values, String value) {
        if (value != null && !value.isBlank()) {
            values.add(value);
        }
    }

    public record Identity(UUID accountId, Set<String> roles, Set<String> permissions) {}
}
