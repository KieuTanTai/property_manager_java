package com.example.ticketandnotification.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.shared.enums.ENotificationType;
import com.example.shared.enums.ETicketType;
import org.junit.jupiter.api.Test;

class TypeConverterTest {
    private final TicketTypeConverter ticketConverter = new TicketTypeConverter();
    private final NotificationTypeConverter notificationConverter = new NotificationTypeConverter();

    @Test
    void ticketTypeReadsLowercaseDatabaseValueAndWritesLowercase() {
        assertEquals(ETicketType.Review, ticketConverter.convertToEntityAttribute("review"));
        assertEquals("review", ticketConverter.convertToDatabaseColumn(ETicketType.Review));
    }

    @Test
    void notificationTypeReadsLowercaseDatabaseValueAndWritesLowercase() {
        assertEquals(ENotificationType.Violation, notificationConverter.convertToEntityAttribute("violation"));
        assertEquals("violation", notificationConverter.convertToDatabaseColumn(ENotificationType.Violation));
    }

    @Test
    void convertersAcceptValuesWithDifferentCasing() {
        assertEquals(ETicketType.Feedback, ticketConverter.convertToEntityAttribute("FEEDBACK"));
        assertEquals(ENotificationType.Ticket, notificationConverter.convertToEntityAttribute("Ticket"));
    }
}
