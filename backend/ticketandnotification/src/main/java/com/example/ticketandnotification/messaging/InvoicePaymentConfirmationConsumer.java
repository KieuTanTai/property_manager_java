package com.example.ticketandnotification.messaging;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("worker")
public class InvoicePaymentConfirmationConsumer {
    private static final Logger log = LoggerFactory.getLogger(InvoicePaymentConfirmationConsumer.class);
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");

    private final ObjectMapper mapper;
    private final IdentityAccountEmailClient identity;
    private final JavaMailSender mailSender;
    private final String from;

    public InvoicePaymentConfirmationConsumer(ObjectMapper mapper, IdentityAccountEmailClient identity,
            JavaMailSender mailSender,
            @Value("${spring.mail.from:${CONTRACT_SMTP_FROM:${CONTRACT_SMTP_USERNAME:}}}") String from) {
        this.mapper = mapper;
        this.identity = identity;
        this.mailSender = mailSender;
        this.from = from;
    }

    @RabbitListener(queues = "${ticket-notification.rabbit.invoice-payment-queue:invoice.payment.confirmations}")
    public void sendConfirmation(String payload) throws Exception {
        JsonNode event = mapper.readTree(payload);
        UUID invoiceId = UUID.fromString(requiredText(event, "invoiceId"));
        UUID accountId = UUID.fromString(requiredText(event, "accountId"));
        BigDecimal amount = new BigDecimal(requiredText(event, "amount"));
        OffsetDateTime paymentDate = OffsetDateTime.parse(requiredText(event, "paymentDate"));
        String recipient = identity.findEmail(accountId);

        String reference = optionalText(event, "transactionReference");
        String bankName = optionalText(event, "bankName");
        SimpleMailMessage message = new SimpleMailMessage();
        if (from != null && !from.isBlank()) message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("Xác nhận thanh toán hóa đơn " + invoiceId);
        message.setText("Xin chào,\n\n"
                + "Hệ thống xác nhận hóa đơn " + invoiceId + " đã được thanh toán thành công.\n"
                + "Số tiền: " + String.format(VIETNAMESE, "%,.0f", amount) + " VND\n"
                + "Thời gian thanh toán: " + paymentDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss XXX", VIETNAMESE)) + "\n"
                + (reference.isBlank() ? "" : "Mã giao dịch: " + reference + "\n")
                + (bankName.isBlank() ? "" : "Ngân hàng: " + bankName + "\n")
                + "\nTrân trọng,\nProperty Manager");
        mailSender.send(message);
        log.info("Invoice payment confirmation email sent for invoice {}", invoiceId);
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Invoice payment event is missing " + field);
        }
        return value.asText();
    }

    private static String optionalText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText("");
    }
}
