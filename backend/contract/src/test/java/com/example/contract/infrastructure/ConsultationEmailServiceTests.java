package com.example.contract.infrastructure;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ConsultationEmailServiceTests {

    @Test
    void sendsConsultationToConfiguredMailboxAndAllowsReplyToSender() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        ConsultationEmailService service = new ConsultationEmailService(
                mailSender, "office@example.com", "office@example.com",
                "smtp.example.com", 587, "office@example.com", "configured");

        assertEquals("office@example.com", service.send(
                "sender@example.com", "Consultation", "Please call me"));

        var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertArrayEquals(new String[]{"office@example.com"}, message.getValue().getTo());
        assertEquals("office@example.com", message.getValue().getFrom());
        assertEquals("sender@example.com", message.getValue().getReplyTo());
    }

    @Test
    void refusesToSendWhenSmtpConfigurationIsIncomplete() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        ConsultationEmailService service = new ConsultationEmailService(
                mailSender, "", "", "smtp.example.com", 587, "", "");

        assertThrows(IllegalStateException.class,
                () -> service.send("sender@example.com", "Consultation", "Please call me"));
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
