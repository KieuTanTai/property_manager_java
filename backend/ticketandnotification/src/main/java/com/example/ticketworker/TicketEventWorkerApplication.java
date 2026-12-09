package com.example.ticketworker;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;

/** Standalone, non-HTTP process for horizontally scaled RabbitMQ consumers. */
@SpringBootApplication(
        scanBasePackages = "com.example.ticketandnotification.messaging",
        exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class})
public class TicketEventWorkerApplication {
    public static void main(String[] args) {
        new SpringApplicationBuilder(TicketEventWorkerApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("worker")
                .run(args);
    }
}
