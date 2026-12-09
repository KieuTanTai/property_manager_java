package com.example.ticketandnotification.messaging;

import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TicketLifecycleEventRelay {
    private static final Logger log = LoggerFactory.getLogger(TicketLifecycleEventRelay.class);
    private final TicketLifecycleEventPublisher publisher;

    public TicketLifecycleEventRelay(TicketLifecycleEventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void relay(TicketLifecycleEvent event) {
        try {
            publisher.publish(event);
        } catch (AmqpException exception) {
            log.error("Could not publish ticket event after commit: eventId={} ticketId={}",
                    event.eventId(), event.ticketId(), exception);
        }
    }
}
