package com.example.ticketandnotification.realtime;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Component
public class NotificationWebSocketHandshakeInterceptor implements HandshakeInterceptor {
    private final String expectedKey;
    public NotificationWebSocketHandshakeInterceptor(@Value("${internal-api.key:}") String expectedKey) { this.expectedKey = expectedKey; }

    @Override
    public boolean beforeHandshake(org.springframework.http.server.ServerHttpRequest request,
            org.springframework.http.server.ServerHttpResponse response, WebSocketHandler handler,
            Map<String, Object> attributes) {
        String providedKey = request.getHeaders().getFirst("X-Internal-Gateway-Key");
        String accountValue = request.getHeaders().getFirst("X-Authenticated-Account-Id");
        try {
            if (expectedKey.isBlank() || providedKey == null || accountValue == null
                    || !MessageDigest.isEqual(expectedKey.getBytes(StandardCharsets.UTF_8), providedKey.getBytes(StandardCharsets.UTF_8))) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }
            UUID accountId = UUID.fromString(accountValue);
            if (accountId.equals(new UUID(0, 0))) { response.setStatusCode(HttpStatus.UNAUTHORIZED); return false; }
            attributes.put("accountId", accountId);
            return true;
        } catch (IllegalArgumentException ex) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override public void afterHandshake(org.springframework.http.server.ServerHttpRequest request,
            org.springframework.http.server.ServerHttpResponse response, WebSocketHandler handler, Exception ex) { }
}
