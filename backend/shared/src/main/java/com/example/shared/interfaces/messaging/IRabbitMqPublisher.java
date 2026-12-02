package com.example.shared.interfaces.messaging;

public interface IRabbitMqPublisher {

    void publish(String exchange, String routingKey, Object message);
}
