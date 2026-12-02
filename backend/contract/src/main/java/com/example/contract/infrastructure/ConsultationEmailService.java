package com.example.contract.infrastructure;

import com.example.contract.application.ConsultationEmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class ConsultationEmailService implements ConsultationEmailSender {

    private final JavaMailSender sender;
    private final String recipient;
    private final String host;
    private final int port;
    private final String password;

    public ConsultationEmailService(
            JavaMailSender sender,
            @Value("${spring.mail.username:}") String recipient,
            @Value("${spring.mail.host:}") String host,
            @Value("${spring.mail.port:0}") int port,
            @Value("${spring.mail.password:}") String password) {
        this.sender = sender;
        this.recipient = recipient;
        this.host = host;
        this.port = port;
        this.password = password;
    }

    @Override
    public String send(String senderEmail, String subject, String body) {
        if (host.isBlank() || port < 1 || port > 65535 || recipient.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "SMTP configuration is incomplete. Configure the mail host, port, username, and password.");
        
        }SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setReplyTo(senderEmail);
        message.setSubject(subject);
        message.setText(body);
        sender.send(message);
        return recipient;
    }
}
