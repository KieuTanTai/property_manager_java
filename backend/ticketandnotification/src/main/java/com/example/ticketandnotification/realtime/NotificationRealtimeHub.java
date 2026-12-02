package com.example.ticketandnotification.realtime;

import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import tools.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

public final class NotificationRealtimeHub {
    private static final ConcurrentHashMap<UUID, Set<WebSocketSession>> CLIENTS = new ConcurrentHashMap<>();
    private static volatile ObjectMapper mapper = new ObjectMapper();

    private NotificationRealtimeHub() { }

    public static void setObjectMapper(ObjectMapper objectMapper) { mapper = objectMapper; }

    public static void add(UUID accountId, WebSocketSession session) {
        CLIENTS.computeIfAbsent(accountId, ignored -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public static void remove(UUID accountId, WebSocketSession session) {
        Set<WebSocketSession> sessions = CLIENTS.get(accountId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) CLIENTS.remove(accountId, sessions);
        }
    }

    public static void publish(UUID accountId, NotificationResponse notification) {
        Set<WebSocketSession> sessions = CLIENTS.getOrDefault(accountId, Set.of());
        if (sessions.isEmpty()) return;
        try {
            var payload = mapper.createObjectNode()
                    .put("notificationId", notification.notificationId().toString())
                    .put("notificationContent", notification.notificationContent())
                    .put("notificationType", notification.notificationType().name())
                    .put("notificationCreatedAt", notification.notificationCreatedAt() == null
                            ? java.time.Instant.now().toString()
                            : notification.notificationCreatedAt().toString());
            String frame = mapper.createObjectNode()
                    .put("type", 1)
                    .put("target", "ReceiveNotification")
                    .set("arguments", mapper.createArrayNode().add(payload)).toString() + '\u001e';
            for (WebSocketSession session : sessions) {
                try { if (session.isOpen()) synchronized (session) { session.sendMessage(new TextMessage(frame)); } }
                catch (Exception ex) { try { session.close(); } catch (Exception ignored) { } }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Could not serialize realtime notification.", ex);
        }
    }
}
