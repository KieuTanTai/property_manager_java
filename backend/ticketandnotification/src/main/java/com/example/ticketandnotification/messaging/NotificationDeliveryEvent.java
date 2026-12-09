package com.example.ticketandnotification.messaging;

import com.example.ticketandnotification.application.NotificationRecipientCreatedEvent;
import java.util.UUID;

/** Notification recipient event; the message intentionally excludes notification text. */
public record NotificationDeliveryEvent(
        UUID eventId,
        String eventType,
        UUID notificationId,
        UUID recipientAccountId,
        String notificationType,
        long occurredAtEpochMillis) {
    public static NotificationDeliveryEvent from(NotificationRecipientCreatedEvent event) {
        return new NotificationDeliveryEvent(UUID.randomUUID(), "NOTIFICATION_SENT",
                event.notification().notificationId(), event.accountId(),
                event.notification().notificationType().name(), System.currentTimeMillis());
    }
}
