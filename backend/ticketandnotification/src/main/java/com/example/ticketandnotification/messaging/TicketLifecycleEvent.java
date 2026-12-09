package com.example.ticketandnotification.messaging;

import java.util.UUID;

/** Small integration event; media and ticket content are intentionally excluded. */
public record TicketLifecycleEvent(
        UUID eventId,
        String eventType,
        UUID ticketId,
        UUID accountId,
        String ticketType,
        boolean resolved,
        long occurredAtEpochMillis) {
    public static TicketLifecycleEvent created(UUID ticketId, UUID accountId, String type, boolean resolved) {
        return new TicketLifecycleEvent(UUID.randomUUID(), "TICKET_CREATED", ticketId, accountId,
                type, resolved, System.currentTimeMillis());
    }

    public static TicketLifecycleEvent updated(UUID ticketId, UUID accountId, String type, boolean resolved) {
        return new TicketLifecycleEvent(UUID.randomUUID(), "TICKET_UPDATED", ticketId, accountId,
                type, resolved, System.currentTimeMillis());
    }
}
