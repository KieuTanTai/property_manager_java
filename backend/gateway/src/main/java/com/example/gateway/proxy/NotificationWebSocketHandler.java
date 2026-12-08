package com.example.gateway.proxy;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;

@Component
public class NotificationWebSocketHandler extends AbstractWebSocketHandler {

    private final String moduleUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();
    private final ConcurrentMap<String, RelayConnection> connections = new ConcurrentHashMap<>();

    public NotificationWebSocketHandler(@Value("${gateway.modules.ticket-notification}") String moduleUrl) {
        this.moduleUrl = moduleUrl;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession client) throws Exception {
        String path = client.getUri().getRawPath();
        String query = client.getUri().getRawQuery();
        String base = moduleUrl.replaceFirst("^https:", "wss:").replaceFirst("^http:", "ws:");
        URI target = URI.create(base.replaceAll("/$", "") + path + (query == null ? "" : "?" + query));
        RelayConnection connection = new RelayConnection(client);
        connections.put(client.getId(), connection);
        WebSocket.Builder builder = http.newWebSocketBuilder();
        client.getHandshakeHeaders().forEach((name, values) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!Set.of("host", "connection", "upgrade", "content-length", "sec-websocket-key", "sec-websocket-version", "sec-websocket-protocol", "sec-websocket-extensions").contains(lower)
                    && !lower.startsWith("sec-websocket-") && !lower.equals("x-authenticated-account-id") && !lower.equals("x-internal-gateway-key")) {
                values.forEach(value -> builder.header(name, value));
            }
        });
        builder.header("X-Authenticated-Account-Id", String.valueOf(client.getAttributes().get("gateway.accountId")));
        builder.header("X-Internal-Gateway-Key", String.valueOf(client.getAttributes().get("gateway.internalKey")));
        builder.buildAsync(target, new RelayListener(client)).whenComplete((socket, error) -> {
            if (error != null) {
                connections.remove(client.getId(), connection);
                connection.fail();
                return;
            }
            connection.attach(socket);
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession client, TextMessage message) {
        RelayConnection connection = connections.get(client.getId());
        if (connection != null) {
            connection.sendText(message.getPayload(), message.isLast());
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession client, BinaryMessage message) {
        RelayConnection connection = connections.get(client.getId());
        if (connection != null) {
            ByteBuffer source = message.getPayload().asReadOnlyBuffer();
            byte[] payload = new byte[source.remaining()];
            source.get(payload);
            connection.sendBinary(payload, message.isLast());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession client, CloseStatus status) {
        RelayConnection connection = connections.remove(client.getId());
        if (connection != null) {
            connection.close(status);
        }
    }

    @PreDestroy
    public void closeAll() {
        connections.values().forEach(connection -> connection.close(new CloseStatus(WebSocket.NORMAL_CLOSURE, "Gateway stopping")));
        connections.clear();
    }

}
