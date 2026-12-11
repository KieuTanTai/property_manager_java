package com.example.chatbot.auth;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("chatbot")
public class IdentityTokenVerifier {

    private final RestClient identityClient;
    private final String authorizationUrl;
    private final String internalGatewayKey;
    private final ObjectMapper objectMapper;

    public IdentityTokenVerifier(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            @Value("${chatbot.identity.authorization-url:}") String authorizationUrl,
            @Value("${internal-gateway.api-key:}") String internalGatewayKey) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(4));
        this.identityClient = builder.requestFactory(requestFactory).build();
        this.authorizationUrl = authorizationUrl;
        this.internalGatewayKey = internalGatewayKey;
        this.objectMapper = objectMapper;
    }

    public String accountId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ChatbotAuthException("AUTHENTICATION_REQUIRED",
                    "Vui lòng đăng nhập để sử dụng tư vấn.", HttpStatus.UNAUTHORIZED);
        }
        String token = authorization.substring("Bearer ".length()).trim();
        if (token.isEmpty()) {
            throw invalidToken();
        }
        if (authorizationUrl.isBlank() || internalGatewayKey.isBlank()) {
            throw unavailable("Dịch vụ xác thực chưa được cấu hình.");
        }

        try {
            identityClient.post()
                    .uri(authorizationUrl)
                    .header("X-Internal-Gateway-Key", internalGatewayKey)
                    .body(new AuthorizationRequest(token))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403) {
                throw invalidToken();
            }
            throw unavailable("Không thể xác thực phiên đăng nhập.");
        } catch (RestClientException exception) {
            throw unavailable("Không thể kết nối dịch vụ xác thực.");
        }

        try {
            String[] tokenParts = token.split("\\.", -1);
            if (tokenParts.length < 2) throw invalidToken();
            byte[] payload = Base64.getUrlDecoder().decode(tokenParts[1]);
            JsonNode subject = objectMapper.readTree(payload).get("sub");
            String accountId = subject == null ? "" : subject.asText("");
            if (accountId.isBlank() || accountId.length() > 36) throw invalidToken();
            return accountId;
        } catch (ChatbotAuthException exception) {
            throw exception;
        } catch (Exception exception) {
            throw invalidToken();
        }
    }

    private static ChatbotAuthException invalidToken() {
        return new ChatbotAuthException("INVALID_ACCESS_TOKEN",
                "Phiên đăng nhập không hợp lệ hoặc đã hết hạn.", HttpStatus.UNAUTHORIZED);
    }

    private static ChatbotAuthException unavailable(String message) {
        return new ChatbotAuthException("AUTHENTICATION_UNAVAILABLE", message, HttpStatus.SERVICE_UNAVAILABLE);
    }

    private record AuthorizationRequest(String accessToken) {
    }
}
