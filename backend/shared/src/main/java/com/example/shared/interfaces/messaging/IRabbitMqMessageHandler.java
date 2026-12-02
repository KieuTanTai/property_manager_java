package com.example.shared.interfaces.messaging;

public interface IRabbitMqMessageHandler {

    String getQueueName();

    void handle(byte[] body) throws Exception;
}
