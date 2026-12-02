package com.example.ticketandnotification.realtime;

import com.example.ticketandnotification.application.NotificationRecipientCreatedEvent;
import com.example.ticketandnotification.application.NotificationRealtimePublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NotificationRealtimeEventListener {
    private final NotificationRealtimePublisher publisher;

    public NotificationRealtimeEventListener(NotificationRealtimePublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(NotificationRecipientCreatedEvent event) {
        publisher.publishToRecipient(event.accountId(), event.notification());
    }
}
