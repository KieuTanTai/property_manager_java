package com.example.ticketandnotification.presentation.controller;

import com.example.shared.enums.ENotificationType;
import com.example.ticketandnotification.application.usecase.NotificationUseCase;
import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import com.example.ticketandnotification.application.dto.NotificationDtos.UpdateNotificationRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/Notification")
public class NotificationController {
    private final NotificationUseCase notifications;

    public NotificationController(NotificationUseCase notifications) {
        this.notifications = notifications;
    }

    @GetMapping public List<NotificationResponse> getAll() { return notifications.getAll(); }
    @GetMapping("/{id}") public NotificationResponse getById(@PathVariable UUID id) {
        return notifications.getById(id);
    }
    @GetMapping("/by-ids") public List<NotificationResponse> getByIds(
            @RequestParam List<UUID> notificationIds) {
        return notifications.getByIds(notificationIds);
    }
    @GetMapping("/by-sender/{senderAccountId}") public List<NotificationResponse> getBySender(
            @PathVariable UUID senderAccountId) {
        return notifications.getBySender(senderAccountId);
    }
    @GetMapping("/by-recipient/{recipientAccountId}") public List<NotificationResponse> getByRecipient(
            @PathVariable UUID recipientAccountId) {
        return notifications.getByRecipient(recipientAccountId);
    }
    @GetMapping("/by-type/{type}") public List<NotificationResponse> getByType(
            @PathVariable ENotificationType type) {
        return notifications.getByType(type);
    }
    @GetMapping("/by-read-status/{isRead}") public List<NotificationResponse> getByReadStatus(
            @PathVariable boolean isRead) {
        return notifications.getByReadStatus(isRead);
    }

    @PostMapping public NotificationResponse create(@Valid @RequestBody CreateNotificationRequest request) {
        return notifications.create(request);
    }
    @PostMapping("/batch") public int createBatch(
            @Valid @RequestBody List<@Valid CreateNotificationRequest> requests) {
        return notifications.createBatch(requests);
    }
    @PutMapping public NotificationResponse update(@Valid @RequestBody UpdateNotificationRequest request) {
        return notifications.update(request);
    }
    @PutMapping("/batch") public int updateBatch(
            @Valid @RequestBody List<@Valid UpdateNotificationRequest> requests) {
        return notifications.updateBatch(requests);
    }
}
