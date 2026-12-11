package com.example.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BackendApplicationTest {

    @Test
    void chatbotReceivesTheEffectiveDefaultInternalKey() {
        Map<String, String> serviceEnvironment = new HashMap<>();

        BackendApplication.passInternalGatewayKey("chatbot", serviceEnvironment, Map.of());

        assertEquals("local-development-internal-gateway-key",
                serviceEnvironment.get("INTERNAL_GATEWAY_API_KEY"));
    }

    @Test
    void chatbotReceivesConfiguredInternalKey() {
        Map<String, String> serviceEnvironment = new HashMap<>();

        BackendApplication.passInternalGatewayKey(
                "chatbot", serviceEnvironment, Map.of("INTERNAL_GATEWAY_API_KEY", "configured-test-key"));

        assertEquals("configured-test-key", serviceEnvironment.get("INTERNAL_GATEWAY_API_KEY"));
    }
}
