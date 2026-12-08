package com.example.ticketandnotification.realtime;

import com.example.ticketandnotification.application.NotificationRealtimePublisher;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class NotificationWebSocketPublisher implements NotificationRealtimePublisher {
    @Override
    public void publishToRecipient(UUID accountId, NotificationResponse notification) {
        NotificationRealtimeHub.publish(accountId, notification);
    }
}
