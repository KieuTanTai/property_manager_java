package com.example.ticketandnotification.application;

import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import java.util.UUID;

public interface NotificationRealtimePublisher {
    void publishToRecipient(UUID accountId, NotificationResponse notification);
}
