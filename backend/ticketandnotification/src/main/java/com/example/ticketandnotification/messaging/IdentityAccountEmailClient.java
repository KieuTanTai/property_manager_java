package com.example.ticketandnotification.messaging;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class IdentityAccountEmailClient {
    private final RestClient client;
    private final String internalKey;

    public IdentityAccountEmailClient(
            @Value("${identity.internal-base-url:http://localhost:5143}") String baseUrl,
            @Value("${INTERNAL_GATEWAY_API_KEY:}") String internalKey) {
        this.client = RestClient.create(baseUrl);
        this.internalKey = internalKey;
    }

    public String findEmail(UUID accountId) {
        AccountEmail response = client.get()
                .uri("/internal/accounts/{accountId}/email", accountId)
                .header("X-Internal-Gateway-Key", internalKey)
                .retrieve()
                .body(AccountEmail.class);
        if (response == null || response.email() == null || response.email().isBlank()) {
            throw new IllegalStateException("Identity returned no email for account " + accountId);
        }
        return response.email();
    }

    private record AccountEmail(String email) {}
}
