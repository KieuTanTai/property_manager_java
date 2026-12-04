package com.example.ticketandnotification.presentation.controller;

import com.example.ticketandnotification.application.usecase.NotificationRecipientUseCase;
import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRecipientRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationRecipientResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/NotificationRecipient")
public class NotificationRecipientController {
    private final NotificationRecipientUseCase recipients;

    public NotificationRecipientController(NotificationRecipientUseCase recipients) {
        this.recipients = recipients;
    }

    @GetMapping public List<NotificationRecipientResponse> getAll() { return recipients.getAll(); }
    @GetMapping("/by-notification/{notificationId}") public List<NotificationRecipientResponse> getByNotification(
            @PathVariable UUID notificationId) {
        return recipients.getByNotification(notificationId);
    }
    @GetMapping("/by-account/{accountId}") public List<NotificationRecipientResponse> getByAccount(
            @PathVariable UUID accountId) {
        return recipients.getByAccount(accountId);
    }
    @GetMapping("/{notificationId}/{accountId}") public NotificationRecipientResponse getById(
            @PathVariable UUID notificationId, @PathVariable UUID accountId) {
        return recipients.getById(notificationId, accountId);
    }

    @PostMapping public NotificationRecipientResponse add(
            @Valid @RequestBody CreateNotificationRecipientRequest request) {
        return recipients.create(request);
    }
    @PostMapping("/batch") public int addBatch(
            @Valid @RequestBody List<@Valid CreateNotificationRecipientRequest> requests) {
        return recipients.createBatch(requests);
    }
}
