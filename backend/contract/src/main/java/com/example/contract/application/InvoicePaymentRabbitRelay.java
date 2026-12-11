package com.example.contract.application;

import tools.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;

@Component
public class InvoicePaymentRabbitRelay {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InvoicePaymentRabbitRelay.class);
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper;
    private final String exchange;

    public InvoicePaymentRabbitRelay(RabbitTemplate rabbit, ObjectMapper mapper,
            @Value("${ticket-notification.rabbit.exchange:tickets.events}") String exchange) {
        this.rabbit = rabbit;
        this.mapper = mapper;
        this.exchange = exchange;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OnlinePaymentSettlementService.InvoicePaymentSucceededEvent event) {
        try {
            String json = mapper.writeValueAsString(event);
            rabbit.convertAndSend(exchange, "invoice.payment.succeeded", json, message -> {
                message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                message.getMessageProperties().setContentType("application/json");
                message.getMessageProperties().setMessageId(event.invoiceId() + ":" + event.transactionReference());
                return message;
            });
        } catch (Exception exception) {
            log.error("Could not publish invoice payment confirmation event for invoice {}", event.invoiceId(), exception);
        }
    }
}
