package com.example.chatbot.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

class IdentityTokenVerifierTest {

    @Test
    void requiresBearerTokenBeforeCallingIdentity() {
        IdentityTokenVerifier verifier = new IdentityTokenVerifier(
                RestClient.builder(), new ObjectMapper(), "http://identity/internal/auth/authorize", "internal-key");

        ChatbotAuthException exception = assertThrows(ChatbotAuthException.class,
                () -> verifier.accountId("Basic ignored"));

        assertEquals("AUTHENTICATION_REQUIRED", exception.getCode());
    }

    @Test
    void failsClosedWhenIdentityConfigurationIsMissing() {
        IdentityTokenVerifier verifier = new IdentityTokenVerifier(
                RestClient.builder(), new ObjectMapper(), "", "");

        ChatbotAuthException exception = assertThrows(ChatbotAuthException.class,
                () -> verifier.accountId("Bearer token"));

        assertEquals("AUTHENTICATION_UNAVAILABLE", exception.getCode());
    }
}
