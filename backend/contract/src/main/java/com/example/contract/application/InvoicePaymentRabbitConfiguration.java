package com.example.contract.application;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class InvoicePaymentRabbitConfiguration {
    @Bean
    TopicExchange invoiceEventsExchange(@Value("${ticket-notification.rabbit.exchange:tickets.events}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    TopicExchange invoiceEventsDeadLetterExchange(
            @Value("${ticket-notification.rabbit.dead-letter-exchange:tickets.events.dlx}") String name) {
        return new TopicExchange(name, true, false);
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
    Binding invoicePaymentConfirmationBinding(
            @Qualifier("invoicePaymentConfirmationQueue") Queue queue,
            @Qualifier("invoiceEventsExchange") TopicExchange exchange,
            @Value("${ticket-notification.rabbit.invoice-payment-routing-key:invoice.payment.succeeded}") String routingKey) {
        return BindingBuilder.bind(queue).to(exchange).with(routingKey);
    }

    @Bean
    Binding invoicePaymentDeadLetterBinding(
            @Qualifier("invoicePaymentDeadLetterQueue") Queue queue,
            @Qualifier("invoiceEventsDeadLetterExchange") TopicExchange exchange,
            @Value("${ticket-notification.rabbit.invoice-payment-dlq-routing-key:invoice.payment.confirmation.dead}") String routingKey) {
        return BindingBuilder.bind(queue).to(exchange).with(routingKey);
    }
}
