package com.example.shared.messaging;

import com.example.shared.interfaces.messaging.IRabbitMqPublisher;
import com.example.shared.messaging.options.RabbitMqOptions;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitMqPublisher implements IRabbitMqPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final RabbitMqOptions options;

    public RabbitMqPublisher(RabbitTemplate rabbitTemplate, RabbitMqOptions options) {
        this.rabbitTemplate = rabbitTemplate;
        this.options = options;
    }

    @Override
    public void publish(String exchange, String routingKey, Object message) {
        if (exchange == null || exchange.isBlank() || routingKey == null || routingKey.isBlank() || message == null) {
            throw new IllegalArgumentException("Exchange, routing key and message are required.");
        }
        if (options.getExchanges().stream().noneMatch(item -> item.getName().equals(exchange))) {
            throw new IllegalStateException("RabbitMQ exchange '" + exchange + "' is not configured.");
        }
        rabbitTemplate.convertAndSend(exchange, routingKey, message);
    }
}
