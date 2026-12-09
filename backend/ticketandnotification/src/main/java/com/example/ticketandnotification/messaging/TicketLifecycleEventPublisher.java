package com.example.ticketandnotification.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class TicketLifecycleEventPublisher {
    private final RabbitTemplate rabbit;
    private final ObjectMapper objectMapper;
    private final String exchange;

    public TicketLifecycleEventPublisher(RabbitTemplate rabbit, ObjectMapper objectMapper,
            @Value("${ticket-notification.rabbit.exchange:tickets.events}") String exchange) {
        this.rabbit = rabbit;
        this.objectMapper = objectMapper;
        this.exchange = exchange;
    }

    public void publish(TicketLifecycleEvent event) {
        String routingKey = event.eventType().equals("TICKET_CREATED")
                ? "ticket.event.created" : "ticket.event.updated";
        publish(routingKey, event.eventId(), event);
    }

    public void publish(NotificationDeliveryEvent event) {
        publish("notification.event.sent", event.eventId(), event);
    }

    private void publish(String routingKey, java.util.UUID eventId, Object event) {
        try {
            rabbit.convertAndSend(exchange, routingKey, objectMapper.writeValueAsString(event), message -> {
                message.getMessageProperties().setMessageId(eventId.toString());
                message.getMessageProperties().setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT);
                return message;
            });
        } catch (tools.jackson.core.JacksonException exception) {
            throw new IllegalStateException("Could not serialize the RabbitMQ event.", exception);
        }
    }
}
