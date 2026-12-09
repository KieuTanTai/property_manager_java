package com.example.ticketandnotification.messaging;

import com.example.ticketandnotification.application.NotificationRecipientCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NotificationDeliveryEventRelay {
    private static final Logger log = LoggerFactory.getLogger(NotificationDeliveryEventRelay.class);
    private final TicketLifecycleEventPublisher publisher;

    public NotificationDeliveryEventRelay(TicketLifecycleEventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void relay(NotificationRecipientCreatedEvent event) {
        NotificationDeliveryEvent message = NotificationDeliveryEvent.from(event);
        try {
            publisher.publish(message);
        } catch (AmqpException exception) {
            log.error("Could not publish notification delivery after commit: eventId={} notificationId={} recipientAccountId={}",
                    message.eventId(), message.notificationId(), message.recipientAccountId(), exception);
        }
    }
}
