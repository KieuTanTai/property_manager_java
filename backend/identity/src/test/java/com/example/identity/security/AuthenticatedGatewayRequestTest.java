package com.example.identity.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.ObjectMapper;

class AuthenticatedGatewayRequestTest {
    private final AuthenticatedGatewayRequest requests =
            new AuthenticatedGatewayRequest("gateway-key", new ObjectMapper());

    @Test
    void resolvesOnlyGatewayStampedIdentityMatchingTheTokenSubject() {
        UUID accountId = UUID.randomUUID();
        HttpServletRequest request = request(accountId, accountId);

        var identity = requests.resolve(request).orElseThrow();

        assertEquals(accountId, identity.accountId());
        assertTrue(identity.roles().contains("ADMIN"));
        assertTrue(identity.permissions().contains("IDENTITY_ROLE_ASSIGN"));
    }

    @Test
    void rejectsMismatchedGatewayIdentity() {
        HttpServletRequest request = request(UUID.randomUUID(), UUID.randomUUID());

        assertTrue(requests.resolve(request).isEmpty());
    }

    @Test
    void rejectsIncorrectGatewayKey() {
        UUID accountId = UUID.randomUUID();
        HttpServletRequest request = request(accountId, accountId, "incorrect");

        assertTrue(requests.resolve(request).isEmpty());
    }

    private static HttpServletRequest request(UUID headerId, UUID subjectId) {
        return request(headerId, subjectId, "gateway-key");
    }

    private static HttpServletRequest request(UUID headerId, UUID subjectId, String gatewayKey) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Internal-Gateway-Key", gatewayKey);
        request.addHeader("X-Authenticated-Account-Id", headerId.toString());
        String payload = Base64.getUrlEncoder().withoutPadding().encodeToString((
                "{\"sub\":\"" + subjectId + "\",\"roles\":[\"ADMIN\"],"
                        + "\"permissions\":\"IDENTITY_ROLE_ASSIGN\"}")
                .getBytes(StandardCharsets.UTF_8));
        request.addHeader("Authorization", "Bearer e30." + payload + ".signature");
        return request;
    }
}
