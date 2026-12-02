package com.example.shared.messaging.options;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "rabbitmq")
public class RabbitMqOptions {

    private String hostName = "localhost";
    private int port = 5672;
    private String userName = "guest";
    private String password = "guest";
    private String virtualHost = "/";
    private List<RabbitMqExchangeOptions> exchanges = new ArrayList<>();
    private List<RabbitMqQueueOptions> queues = new ArrayList<>();

    public String getHostName() {
        return hostName;
    }

    public void setHostName(String v) {
        hostName = v;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int v) {
        port = v;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String v) {
        userName = v;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String v) {
        password = v;
    }

    public String getVirtualHost() {
        return virtualHost;
    }

    public void setVirtualHost(String v) {
        virtualHost = v;
    }

    public List<RabbitMqExchangeOptions> getExchanges() {
        return exchanges;
    }

    public void setExchanges(List<RabbitMqExchangeOptions> v) {
        exchanges = v;
    }

    public List<RabbitMqQueueOptions> getQueues() {
        return queues;
    }

    public void setQueues(List<RabbitMqQueueOptions> v) {
        queues = v;
    }
}
