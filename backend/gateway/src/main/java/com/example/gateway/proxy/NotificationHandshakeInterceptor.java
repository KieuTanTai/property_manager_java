package com.example.gateway.proxy;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.net.URI;
import java.util.*;

@Component
public class NotificationHandshakeInterceptor implements HandshakeInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(NotificationHandshakeInterceptor.class);
    private final RestTemplate client;
    private final ObjectMapper mapper;
    private final String identityUrl, internalKey;

    public NotificationHandshakeInterceptor(ObjectMapper mapper,
            @Value("${gateway.modules.identity}") String identityUrl,
            @Value("${gateway.internal-api-key:}") String internalKey,
            @Value("${gateway.request-timeout-seconds:60}") int timeoutSeconds) {
        this.mapper = mapper;
        this.identityUrl = identityUrl;
        this.internalKey = internalKey;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(java.time.Duration.ofSeconds(timeoutSeconds));
        factory.setReadTimeout(java.time.Duration.ofSeconds(timeoutSeconds));
        this.client = new RestTemplate(factory);
        this.client.setErrorHandler(new org.springframework.web.client.ResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) {
                return false;
            }

            @Override
            public void handleError(URI url, HttpMethod method, ClientHttpResponse response) {
            }
        });
    }

    @Override
    public boolean beforeHandshake(org.springframework.http.server.ServerHttpRequest request,
            org.springframework.http.server.ServerHttpResponse response, WebSocketHandler handler, Map<String, Object> attributes) {
        String token = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (token != null && token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            token = token.substring(7).trim();
        }
        if ((token == null || token.isBlank()) && request.getURI().getRawQuery() != null) {
            for (String item : request.getURI().getRawQuery().split("&")) {
                if (item.startsWith("access_token=")) {
                    token = java.net.URLDecoder.decode(item.substring(13), java.nio.charset.StandardCharsets.UTF_8);
                }
            }
        }
        if (token == null || token.isBlank() || internalKey.isBlank()) {
            logger.warn("Notification WebSocket handshake rejected: access token present={}, gateway key configured={}",
                    token != null && !token.isBlank(), !internalKey.isBlank());
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Internal-Gateway-Key", internalKey);
            var result = client.postForEntity(identityUrl.replaceAll("/+$", "") + "/internal/auth/authorize", new HttpEntity<>(Map.of("accessToken", token), headers), byte[].class);
            if (result.getStatusCode().value() != 204) {
                logger.warn("Notification WebSocket handshake authorization rejected by Identity with HTTP {}",
                        result.getStatusCode().value());
                response.setStatusCode(result.getStatusCode().value() == 403 ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.UNAUTHORIZED);
                return false;
            }
            String[] parts = token.split("\\.");
            JsonNode body = mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            String accountId = body.path("sub").asText();
            UUID.fromString(accountId);
            attributes.put("gateway.accountId", accountId);
            attributes.put("gateway.internalKey", internalKey);
            return true;
        } catch (RestClientException ex) {
            logger.warn("Notification WebSocket handshake could not reach Identity ({})",
                    ex.getClass().getSimpleName());
            response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
            return false;
        } catch (Exception ex) {
            logger.warn("Notification WebSocket handshake token validation failed ({})",
                    ex.getClass().getSimpleName());
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(org.springframework.http.server.ServerHttpRequest request,
            org.springframework.http.server.ServerHttpResponse response, WebSocketHandler handler, Exception exception) {
    }
}
