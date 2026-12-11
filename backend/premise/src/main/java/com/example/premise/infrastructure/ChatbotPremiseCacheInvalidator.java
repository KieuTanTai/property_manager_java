package com.example.premise.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ChatbotPremiseCacheInvalidator {

    private static final Logger log = LoggerFactory.getLogger(ChatbotPremiseCacheInvalidator.class);

    private final RestClient client;
    private final String baseUrl;
    private final String internalApiKey;

    public ChatbotPremiseCacheInvalidator(
            RestClient.Builder builder,
            @Value("${chatbot.base-url:http://localhost:8001}") String baseUrl,
            @Value("${internal-api.key:}") String internalApiKey) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.client = builder.requestFactory(requestFactory).build();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.internalApiKey = internalApiKey;
    }

    public void removePremises(Collection<UUID> premiseIds) {
        if (premiseIds == null) {
            return;
        }
        List<String> ids = premiseIds.stream()
                .filter(id -> id != null && !new UUID(0, 0).equals(id))
                .distinct()
                .map(UUID::toString)
                .toList();
        if (ids.isEmpty()) {
            return;
        }
        if (internalApiKey == null || internalApiKey.isBlank()) {
            log.warn("Chatbot premise cache was not invalidated because the internal API key is missing.");
            return;
        }

        Runnable invalidation = () -> sendInvalidation(ids);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    invalidation.run();
                }
            });
        } else {
            invalidation.run();
        }
    }

    public void replacePremises(List<Map<String, Object>> premises) {
        List<Map<String, Object>> snapshot = premises.stream().map(Map::copyOf).toList();
        if (internalApiKey == null || internalApiKey.isBlank()) {
            log.warn("Chatbot premise cache was not refreshed because the internal API key is missing.");
            return;
        }

        Runnable replacement = () -> sendReplacement(snapshot);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    replacement.run();
                }
            });
        } else {
            replacement.run();
        }
    }

    private void sendInvalidation(List<String> ids) {
        try {
            client.post()
                    .uri(baseUrl + "/api/internal/premises/cache/invalidate/")
                    .header("X-Internal-Api-Key", internalApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("premiseIds", ids))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.warn("Chatbot premise cache could not be invalidated: {}", exception.getMessage());
        }
    }

    private void sendReplacement(List<Map<String, Object>> premises) {
        try {
            client.post()
                    .uri(baseUrl + "/api/internal/premises/cache/replace/")
                    .header("X-Internal-Api-Key", internalApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("premises", premises))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.error("Chatbot premise cache could not be refreshed.", exception);
        }
    }
}
