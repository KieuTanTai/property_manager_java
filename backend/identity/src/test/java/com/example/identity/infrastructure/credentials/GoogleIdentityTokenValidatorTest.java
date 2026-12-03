package com.example.identity.infrastructure.credentials;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.identity.interfaces.credentials.GoogleIdentity;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class GoogleIdentityTokenValidatorTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void acceptsVerifiedGoogleClaimsAndNormalizesEmail() throws Exception {
        var claims = objectMapper.readTree("""
                {
                  "aud":"client-id",
                  "iss":"https://accounts.google.com",
                  "email_verified":"true",
                  "sub":"google-subject",
                  "email":" Person@Example.com ",
                  "exp":"101"
                }
                """);

        GoogleIdentity identity = GoogleIdentityTokenValidator.validateClaims(claims, "client-id", 100);

        assertEquals(new GoogleIdentity("google-subject", "person@example.com"), identity);
    }

    @Test
    void rejectsWrongAudienceAndExpiredClaims() throws Exception {
        var wrongAudience = objectMapper.readTree("""
                {"aud":"other-client","iss":"accounts.google.com","email_verified":true,
                 "sub":"google-subject","email":"person@example.com","exp":101}
                """);
        var expired = objectMapper.readTree("""
                {"aud":"client-id","iss":"accounts.google.com","email_verified":true,
                 "sub":"google-subject","email":"person@example.com","exp":100}
                """);

        assertThrows(SecurityException.class,
                () -> GoogleIdentityTokenValidator.validateClaims(wrongAudience, "client-id", 100));
        assertThrows(SecurityException.class,
                () -> GoogleIdentityTokenValidator.validateClaims(expired, "client-id", 100));
    }
}
