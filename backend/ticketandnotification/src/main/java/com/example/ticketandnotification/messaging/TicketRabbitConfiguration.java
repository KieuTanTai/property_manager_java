package com.example.ticketandnotification.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration(proxyBeanMethods = false)
@EnableRabbit
public class TicketRabbitConfiguration {
    @Bean
    TopicExchange ticketEventsExchange(@Value("${ticket-notification.rabbit.exchange:tickets.events}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    TopicExchange ticketEventsDeadLetterExchange(
            @Value("${ticket-notification.rabbit.dead-letter-exchange:tickets.events.dlx}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    Queue ticketEventsQueue(
            @Value("${ticket-notification.rabbit.queue:tickets.events.worker}") String name,
            @Value("${ticket-notification.rabbit.dead-letter-exchange:tickets.events.dlx}") String deadLetterExchange,
            @Value("${ticket-notification.rabbit.dead-letter-routing-key:tickets.events.dead}") String deadLetterRoutingKey) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(deadLetterExchange)
                .deadLetterRoutingKey(deadLetterRoutingKey)
                .build();
    }

    @Bean
    Queue ticketEventsDeadLetterQueue(
            @Value("${ticket-notification.rabbit.dead-letter-queue:tickets.events.dead-queue}") String name) {
        return QueueBuilder.durable(name).build();
    }

    @Bean
    Binding ticketEventsBinding(@Qualifier("ticketEventsQueue") Queue ticketEventsQueue,
            @Qualifier("ticketEventsExchange") TopicExchange ticketEventsExchange,
            @Value("${ticket-notification.rabbit.routing-pattern:ticket.event.#}") String pattern) {
        return BindingBuilder.bind(ticketEventsQueue).to(ticketEventsExchange).with(pattern);
    }

    @Bean
    Binding notificationEventsBinding(@Qualifier("ticketEventsQueue") Queue ticketEventsQueue,
            @Qualifier("ticketEventsExchange") TopicExchange ticketEventsExchange,
            @Value("${ticket-notification.rabbit.notification-routing-pattern:notification.event.#}") String pattern) {
        return BindingBuilder.bind(ticketEventsQueue).to(ticketEventsExchange).with(pattern);
    }

    @Bean
    Binding ticketEventsDeadLetterBinding(@Qualifier("ticketEventsDeadLetterQueue") Queue ticketEventsDeadLetterQueue,
            @Qualifier("ticketEventsDeadLetterExchange") TopicExchange ticketEventsDeadLetterExchange,
            @Value("${ticket-notification.rabbit.dead-letter-routing-key:tickets.events.dead}") String routingKey) {
        return BindingBuilder.bind(ticketEventsDeadLetterQueue).to(ticketEventsDeadLetterExchange).with(routingKey);
    }

    @Bean
    Queue invoicePaymentConfirmationQueue(
            @Value("${ticket-notification.rabbit.invoice-payment-queue:invoice.payment.confirmations}") String name,
            @Value("${ticket-notification.rabbit.dead-letter-exchange:tickets.events.dlx}") String deadLetterExchange,
            @Value("${ticket-notification.rabbit.invoice-payment-dlq-routing-key:invoice.payment.confirmation.dead}") String deadLetterRoutingKey) {
        return QueueBuilder.durable(name).deadLetterExchange(deadLetterExchange)
                .deadLetterRoutingKey(deadLetterRoutingKey).build();
    }

    @Bean
    Queue invoicePaymentDeadLetterQueue(
            @Value("${ticket-notification.rabbit.invoice-payment-dlq:invoice.payment.confirmations.dead-queue}") String name) {
        return QueueBuilder.durable(name).build();
    }

    @Bean
    Binding invoicePaymentConfirmationBinding(@Qualifier("invoicePaymentConfirmationQueue") Queue queue,
            @Qualifier("ticketEventsExchange") TopicExchange exchange,
            @Value("${ticket-notification.rabbit.invoice-payment-routing-key:invoice.payment.succeeded}") String routingKey) {
        return BindingBuilder.bind(queue).to(exchange).with(routingKey);
    }

    @Bean
    Binding invoicePaymentDeadLetterBinding(@Qualifier("invoicePaymentDeadLetterQueue") Queue queue,
            @Qualifier("ticketEventsDeadLetterExchange") TopicExchange exchange,
            @Value("${ticket-notification.rabbit.invoice-payment-dlq-routing-key:invoice.payment.confirmation.dead}") String routingKey) {
        return BindingBuilder.bind(queue).to(exchange).with(routingKey);
    }
}
