package com.example.contract.infrastructure;

import com.example.contract.application.PremiseSynchronizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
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
    public BigDecimal assignPremises(UUID contractId, List<UUID> premiseIds) {
        requireApiKey();
        return Objects.requireNonNull(client.post()
                        .uri("/api/Premise/rental-sync")
                        .header("X-Internal-Api-Key", apiKey)
                        .body(new PremiseAssignment(contractId, premiseIds))
                        .retrieve()
                        .body(PremiseSyncResult.class))
                .totalBasePrice();
    }

    @Override
    public void setPremisesStatus(UUID contractId, String status) {
        requireApiKey();
        client.put()
                .uri("/api/Premise/rental-sync/{contractId}/{status}", contractId, status)
                .header("X-Internal-Api-Key", apiKey)
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public void releasePremises(UUID contractId) {
        requireApiKey();
        client.delete()
                .uri("/api/Premise/rental-sync/{id}", contractId)
                .header("X-Internal-Api-Key", apiKey)
                .retrieve()
                .toBodilessEntity();
    }

    private void requireApiKey() {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("Configure internal-api.key for premise synchronization");
        }
    }

    private record PremiseAssignment(UUID contractId, List<UUID> premiseIds) {}

    private record PremiseSyncResult(BigDecimal totalBasePrice) {}
}
