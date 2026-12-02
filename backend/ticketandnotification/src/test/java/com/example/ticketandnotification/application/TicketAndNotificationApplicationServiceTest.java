package com.example.ticketandnotification.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.shared.enums.ENotificationType;
import com.example.shared.enums.ETicketType;
import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRecipientRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationRecipientResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketRequest;
import com.example.ticketandnotification.model.NotificationModel;
import com.example.ticketandnotification.model.NotificationRecipientModel;
import com.example.ticketandnotification.model.TicketModel;
import com.example.ticketandnotification.repository.NotificationRecipientRepository;
import com.example.ticketandnotification.repository.NotificationRepository;
import com.example.ticketandnotification.repository.TicketRepository;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class TicketAndNotificationApplicationServiceTest {
    @Test
    void ticketBatchRejectsEmptyRequestBeforePersistence() {
        TicketRepository repository = org.mockito.Mockito.mock(TicketRepository.class);
        TicketApplicationService service = new TicketApplicationService(repository);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.createBatch(java.util.List.of()));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertThrows(ResponseStatusException.class,
                () -> service.createBatch(Collections.singletonList(null)));
        verifyNoInteractions(repository);
    }

    @Test
    void ticketUpdateReturnsCompatibilityDtoRatherThanEntity() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        TicketModel ticket = new TicketModel(id, accountId, "old", ETicketType.Feedback, false);
        TicketRepository repository = org.mockito.Mockito.mock(TicketRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(ticket));
        when(repository.save(ticket)).thenReturn(ticket);
        TicketApplicationService service = new TicketApplicationService(repository);

        TicketResponse response = service.update(new UpdateTicketRequest(
                id, accountId, "updated", ETicketType.Review, true));

        assertEquals(id, response.ticketId());
        assertEquals("updated", response.ticketContent());
        assertEquals(ETicketType.Review, response.ticketType());
        assertEquals(true, response.ticketIsResolved());
        assertEquals(java.util.List.of(), response.ticketMedias());
        verify(repository).save(ticket);
    }

    @Test
    void recipientCreationPersistsBeforePublishingRealtimeEvent() {
        UUID notificationId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        NotificationModel notification = new NotificationModel(
                UUID.randomUUID(), "message", ENotificationType.Other);
        NotificationRecipientRepository recipients =
                org.mockito.Mockito.mock(NotificationRecipientRepository.class);
        NotificationRepository notifications = org.mockito.Mockito.mock(NotificationRepository.class);
        ApplicationEventPublisher events = org.mockito.Mockito.mock(ApplicationEventPublisher.class);
        when(notifications.findById(notificationId)).thenReturn(Optional.of(notification));
        when(recipients.save(any(NotificationRecipientModel.class))).thenAnswer(call -> call.getArgument(0));
        NotificationRecipientApplicationService service =
                new NotificationRecipientApplicationService(recipients, notifications, events);

        NotificationRecipientResponse response = service.create(
                new CreateNotificationRecipientRequest(notificationId, accountId));

        assertEquals(notificationId, response.notificationId());
        assertEquals(accountId, response.accountId());
        InOrder order = inOrder(recipients, events);
        order.verify(recipients).save(any(NotificationRecipientModel.class));
        order.verify(events).publishEvent(any(NotificationRecipientCreatedEvent.class));
    }

    @Test
    void existingRecipientIsRejectedWithoutPublishing() {
        UUID notificationId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        NotificationRecipientRepository recipients =
                org.mockito.Mockito.mock(NotificationRecipientRepository.class);
        NotificationRepository notifications = org.mockito.Mockito.mock(NotificationRepository.class);
        ApplicationEventPublisher events = org.mockito.Mockito.mock(ApplicationEventPublisher.class);
        when(recipients.existsById(any())).thenReturn(true);
        NotificationRecipientApplicationService service =
                new NotificationRecipientApplicationService(recipients, notifications, events);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(new CreateNotificationRecipientRequest(notificationId, accountId)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(notifications, never()).findById(notificationId);
        verify(recipients, never()).save(any());
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void recipientResponseKeepsTheFlatApiPayload() {
        UUID notificationId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        String json = new ObjectMapper().writeValueAsString(
                new NotificationRecipientResponse(notificationId, accountId));

        assertTrue(json.contains("\"notificationId\":\"" + notificationId + "\""));
        assertTrue(json.contains("\"accountId\":\"" + accountId + "\""));
        assertFalse(json.contains("\"id\""));
    }
}
