package com.example.contract.infrastructure;

import com.example.contract.application.PremiseSynchronizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.UUID;

@Component
public class PremiseSyncClient implements PremiseSynchronizer {

    private final RestClient client;
    private final String apiKey;

    public PremiseSyncClient(RestClient.Builder builder, @Value("${module-urls.premise:http://localhost:5038}") String premise, @Value("${internal-api.key:}") String apiKey) {
        client = builder.baseUrl(premise).build();
        this.apiKey = apiKey;
    }

    @Override
    public void releasePremises(UUID contractId) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("Configure internal-api.key for premise synchronization");
        
        }client.delete().uri("/api/Premise/rental-sync/{id}", contractId).header("X-Internal-Api-Key", apiKey).retrieve().toBodilessEntity();
    }
}
