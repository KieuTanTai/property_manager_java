package com.example.ticketandnotification.application.usecase;

import com.example.shared.enums.ENotificationType;
import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import com.example.ticketandnotification.application.dto.NotificationDtos.UpdateNotificationRequest;
import java.util.List;
import java.util.UUID;

public interface NotificationUseCase {
    List<NotificationResponse> getAll();
    NotificationResponse getById(UUID id);
    List<NotificationResponse> getByIds(List<UUID> ids);
    List<NotificationResponse> getBySender(UUID senderAccountId);
    List<NotificationResponse> getByRecipient(UUID recipientAccountId);
    List<NotificationResponse> getByType(ENotificationType type);
    List<NotificationResponse> getByReadStatus(boolean isRead);
    NotificationResponse create(CreateNotificationRequest request);
    int createBatch(List<CreateNotificationRequest> requests);
    NotificationResponse update(UpdateNotificationRequest request);
    int updateBatch(List<UpdateNotificationRequest> requests);
}
