package com.example.ticketandnotification.application.dto;

import com.example.shared.enums.ENotificationType;
import com.example.ticketandnotification.model.NotificationModel;
import com.example.ticketandnotification.model.NotificationRecipientModel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() { }

    public record CreateNotificationRequest(
            @NotNull UUID senderAccountId,
            @NotBlank @Size(max = 255) String content,
            ENotificationType type) {
        public CreateNotificationRequest {
            if (type == null) type = ENotificationType.Other;
        }
    }

    public record UpdateNotificationRequest(
            @NotNull UUID notificationId,
            @NotNull UUID senderAccountId,
            @NotNull ENotificationType type,
            @NotBlank @Size(max = 255) String content,
            boolean isRead) { }

    public record NotificationResponse(
            UUID notificationId,
            UUID notificationSenderAccountId,
            ENotificationType notificationType,
            String notificationContent,
            boolean notificationIsRead,
            LocalDateTime notificationCreatedAt,
            LocalDateTime notificationUpdatedAt,
            List<NotificationRecipientResponse> notificationRecipients) {
        public static NotificationResponse from(NotificationModel notification) {
            return new NotificationResponse(
                    notification.getNotificationId(),
                    notification.getNotificationSenderAccountId(),
                    notification.getNotificationType(),
                    notification.getNotificationContent(),
                    notification.isNotificationIsRead(),
                    notification.getNotificationCreatedAt(),
                    notification.getNotificationUpdatedAt(),
                    notification.getNotificationRecipients().stream()
                            .map(NotificationRecipientResponse::from).toList());
        }
    }

    public record NotificationRecipientResponse(UUID notificationId, UUID accountId) {
        public static NotificationRecipientResponse from(NotificationRecipientModel recipient) {
            return new NotificationRecipientResponse(
                    recipient.getNotificationId(), recipient.getAccountId());
        }
    }

    public record CreateNotificationRecipientRequest(
            @NotNull UUID notificationId,
            @NotNull UUID accountId) { }
}
