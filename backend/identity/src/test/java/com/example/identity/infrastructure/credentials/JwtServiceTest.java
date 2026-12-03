package com.example.identity.infrastructure.credentials;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.identity.models.account.AccountModel;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class JwtServiceTest {
    @Test
    void validatesItsRsaTokenAndRejectsTamperedPayload() {
        JwtService jwtService = new JwtService(new ObjectMapper(), "issuer", "audience", 1, 12, 1, 1);
        String token = jwtService.generateAccessToken(new AccountModel("user@example.com", "password-hash"));

        assertTrue(jwtService.isValid(token));
        String[] parts = token.split("\\.");
        parts[1] = (parts[1].charAt(0) == 'a' ? "b" : "a") + parts[1].substring(1);
        assertFalse(jwtService.isValid(String.join(".", parts)));
        assertFalse(jwtService.isValid(""));
    }
}
