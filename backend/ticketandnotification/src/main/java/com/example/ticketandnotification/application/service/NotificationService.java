package com.example.ticketandnotification.application.service;

import com.example.shared.enums.ENotificationType;
import com.example.ticketandnotification.application.usecase.NotificationUseCase;
import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import com.example.ticketandnotification.application.dto.NotificationDtos.UpdateNotificationRequest;
import com.example.ticketandnotification.model.NotificationModel;
import com.example.ticketandnotification.repository.NotificationRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class NotificationService implements NotificationUseCase {
    private static final UUID EMPTY_ID = new UUID(0, 0);
    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override public List<NotificationResponse> getAll() {
        return notifications.findAll().stream().map(NotificationResponse::from).toList();
    }

    @Override public NotificationResponse getById(UUID id) {
        return notifications.findById(id).map(NotificationResponse::from)
                .orElseThrow(NotificationService::notFound);
    }

    @Override public List<NotificationResponse> getByIds(List<UUID> ids) {
        requireIds(ids);
        return notifications.findAllById(ids).stream().map(NotificationResponse::from).toList();
    }

    @Override public List<NotificationResponse> getBySender(UUID senderAccountId) {
        requireId(senderAccountId, "A valid sender account id is required.");
        return notifications.findByNotificationSenderAccountId(senderAccountId).stream()
                .map(NotificationResponse::from).toList();
    }

    @Override public List<NotificationResponse> getByRecipient(UUID recipientAccountId) {
        requireId(recipientAccountId, "A valid recipient account id is required.");
        return notifications.findByRecipientAccountId(recipientAccountId).stream()
                .map(NotificationResponse::from).toList();
    }

    @Override public List<NotificationResponse> getByType(ENotificationType type) {
        if (type == null) throw badRequest("Notification type is invalid.");
        return notifications.findByNotificationType(type).stream()
                .map(NotificationResponse::from).toList();
    }

    @Override public List<NotificationResponse> getByReadStatus(boolean isRead) {
        return notifications.findByNotificationIsRead(isRead).stream()
                .map(NotificationResponse::from).toList();
    }

    @Override
    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        requireId(request.senderAccountId(), "A valid sender account id is required.");
        return NotificationResponse.from(notifications.save(new NotificationModel(
                request.senderAccountId(), request.content(), request.type())));
    }

    @Override
    @Transactional
    public int createBatch(List<CreateNotificationRequest> requests) {
        requireItems(requests);
        List<NotificationModel> items = requests.stream().map(request -> {
            requireId(request.senderAccountId(), "A valid sender account id is required.");
            return new NotificationModel(request.senderAccountId(), request.content(), request.type());
        }).toList();
        return notifications.saveAll(items).size();
    }

    @Override
    @Transactional
    public NotificationResponse update(UpdateNotificationRequest request) {
        requireId(request.notificationId(), "A valid notification id is required.");
        requireId(request.senderAccountId(), "A valid sender account id is required.");
        NotificationModel notification = findForUpdate(request.notificationId());
        apply(notification, request);
        return NotificationResponse.from(notifications.save(notification));
    }

    @Override
    @Transactional
    public int updateBatch(List<UpdateNotificationRequest> requests) {
        requireItems(requests);
        List<NotificationModel> updates = requests.stream().map(request -> {
            requireId(request.notificationId(), "A valid notification id is required.");
            requireId(request.senderAccountId(), "A valid sender account id is required.");
            NotificationModel notification = findForUpdate(request.notificationId());
            apply(notification, request);
            return notification;
        }).toList();
        return notifications.saveAll(updates).size();
    }

    private NotificationModel findForUpdate(UUID id) {
        return notifications.findById(id).orElseThrow(NotificationService::notFound);
    }

    private static void apply(NotificationModel notification, UpdateNotificationRequest request) {
        notification.setNotificationSenderAccountId(request.senderAccountId());
        notification.setNotificationType(request.type());
        notification.setNotificationContent(request.content());
        notification.setNotificationIsRead(request.isRead());
    }

    private static void requireIds(List<UUID> ids) {
        requireItems(ids);
        ids.forEach(id -> requireId(id, "At least one valid notification id is required."));
    }

    private static void requireItems(List<?> items) {
        if (items == null || items.isEmpty()) throw badRequest("Notification collection cannot be empty.");
        if (items.stream().anyMatch(java.util.Objects::isNull)) {
            throw badRequest("Notification collection cannot contain null values.");
        }
    }

    private static void requireId(UUID id, String message) {
        if (id == null || EMPTY_ID.equals(id)) throw badRequest(message);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification was not found.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
