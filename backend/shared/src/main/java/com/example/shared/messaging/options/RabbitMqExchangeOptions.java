package com.example.shared.messaging.options;

public class RabbitMqExchangeOptions {

    private String name = "";
    private String type = "topic";
    private boolean durable = true;

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    public String getType() {
        return type;
    }

    public void setType(String v) {
        type = v;
    }

    public boolean isDurable() {
        return durable;
    }

    public void setDurable(boolean v) {
        durable = v;
    }
}
