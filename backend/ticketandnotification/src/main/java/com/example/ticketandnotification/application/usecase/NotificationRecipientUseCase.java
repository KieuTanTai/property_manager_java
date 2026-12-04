package com.example.ticketandnotification.application.usecase;

import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRecipientRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationRecipientResponse;
import java.util.List;
import java.util.UUID;

public interface NotificationRecipientUseCase {
    List<NotificationRecipientResponse> getAll();
    List<NotificationRecipientResponse> getByNotification(UUID notificationId);
    List<NotificationRecipientResponse> getByAccount(UUID accountId);
    NotificationRecipientResponse getById(UUID notificationId, UUID accountId);
    NotificationRecipientResponse create(CreateNotificationRecipientRequest request);
    int createBatch(List<CreateNotificationRecipientRequest> requests);
}
