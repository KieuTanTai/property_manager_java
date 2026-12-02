package com.example.shared.messaging.options;

import java.util.ArrayList;
import java.util.List;

public class RabbitMqQueueOptions {

    private String name = "";
    private boolean durable = true;
    private String exchange = "";
    private List<String> routingKeys = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    public boolean isDurable() {
        return durable;
    }

    public void setDurable(boolean v) {
        durable = v;
    }

    public String getExchange() {
        return exchange;
    }

    public void setExchange(String v) {
        exchange = v;
    }

    public List<String> getRoutingKeys() {
        return routingKeys;
    }

    public void setRoutingKeys(List<String> v) {
        routingKeys = v;
    }
}
