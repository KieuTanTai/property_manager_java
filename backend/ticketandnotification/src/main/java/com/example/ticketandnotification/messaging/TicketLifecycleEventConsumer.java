package com.example.ticketandnotification.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("worker")
public class TicketLifecycleEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(TicketLifecycleEventConsumer.class);
    private final ObjectMapper objectMapper;
    private final String workerId;

    public TicketLifecycleEventConsumer(ObjectMapper objectMapper,
            @Value("${ticket-notification.worker-id:${HOSTNAME:local-worker}}") String workerId) {
        this.objectMapper = objectMapper;
        this.workerId = workerId;
    }

    @RabbitListener(queues = "${ticket-notification.rabbit.queue:tickets.events.worker}",
            concurrency = "${ticket-notification.rabbit.consumer-concurrency:1}")
    public void consume(String payload) throws tools.jackson.core.JacksonException {
        tools.jackson.databind.JsonNode event = objectMapper.readTree(payload);
        String eventType = event.path("eventType").asText();
        if (eventType.startsWith("NOTIFICATION_")) {
            log.info("NOTIFICATION_EVENT_CONSUMED worker={} eventId={} type={} notificationId={} recipientAccountId={} notificationType={}",
                    workerId, event.path("eventId").asText(), eventType,
                    event.path("notificationId").asText(), event.path("recipientAccountId").asText(),
                    event.path("notificationType").asText());
        } else {
            log.info("TICKET_EVENT_CONSUMED worker={} eventId={} type={} ticketId={} accountId={} resolved={}",
                    workerId, event.path("eventId").asText(), eventType,
                    event.path("ticketId").asText(), event.path("accountId").asText(),
                    event.path("resolved").asBoolean());
        }
    }
}
