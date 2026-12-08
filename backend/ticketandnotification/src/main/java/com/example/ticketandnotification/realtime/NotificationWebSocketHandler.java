package com.example.ticketandnotification.realtime;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import jakarta.annotation.PreDestroy;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class NotificationWebSocketHandler extends TextWebSocketHandler {
    private static final char RECORD_SEPARATOR = '\u001e';
    private static final TextMessage KEEPALIVE = new TextMessage("{\"type\":6}" + RECORD_SEPARATOR);
    private final ObjectMapper mapper;
    private final ScheduledExecutorService keepAliveExecutor =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "notification-websocket-keepalive");
                thread.setDaemon(true);
                return thread;
            });
    private final ConcurrentHashMap<String, ScheduledFuture<?>> keepAlives = new ConcurrentHashMap<>();

    public NotificationWebSocketHandler(ObjectMapper mapper) {
        this.mapper = mapper;
        NotificationRealtimeHub.setObjectMapper(mapper);
    }

    @Override public void afterConnectionEstablished(WebSocketSession session) {
        NotificationRealtimeHub.add((UUID) session.getAttributes().get("accountId"), session);
        keepAlives.put(session.getId(), keepAliveExecutor.scheduleAtFixedRate(
                () -> sendKeepAlive(session), 15, 15, TimeUnit.SECONDS));
    }

    @Override protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String[] frames = message.getPayload().split(String.valueOf(RECORD_SEPARATOR));
        for (String frame : frames) {
            if (frame.isBlank()) continue;
            JsonNode messageNode = mapper.readTree(frame);
            int type = messageNode.path("type").asInt(0);
            if (type == 0) {
                JsonNode protocol = messageNode.get("protocol");
                if (protocol == null || !"json".equalsIgnoreCase(protocol.asText())) {
                    session.sendMessage(new TextMessage("{\"error\":\"Only the SignalR JSON hub protocol is supported.\"}" + RECORD_SEPARATOR));
                    session.close(CloseStatus.PROTOCOL_ERROR);
                    return;
                }
                session.sendMessage(new TextMessage("{}" + RECORD_SEPARATOR));
            } else if (type == 6) {
                // SignalR ping; no response is required.
            } else if (type == 7) {
                session.close(CloseStatus.NORMAL);
                return;
            }
        }
    }

    @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        NotificationRealtimeHub.remove((UUID) session.getAttributes().get("accountId"), session);
        ScheduledFuture<?> keepAlive = keepAlives.remove(session.getId());
        if (keepAlive != null) keepAlive.cancel(false);
    }

    @PreDestroy
    public void stopKeepAlive() {
        keepAlives.values().forEach(task -> task.cancel(false));
        keepAlives.clear();
        keepAliveExecutor.shutdownNow();
    }

    private static void sendKeepAlive(WebSocketSession session) {
        if (!session.isOpen()) return;
        try {
            synchronized (session) {
                if (session.isOpen()) session.sendMessage(KEEPALIVE);
            }
        } catch (Exception ex) {
            try { session.close(CloseStatus.SERVER_ERROR); } catch (Exception ignored) { }
        }
    }
}
