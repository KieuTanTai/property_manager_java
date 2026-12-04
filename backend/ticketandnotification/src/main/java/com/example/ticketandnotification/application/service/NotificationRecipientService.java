package com.example.ticketandnotification.application.service;

import com.example.ticketandnotification.application.NotificationRecipientCreatedEvent;
import com.example.ticketandnotification.application.dto.NotificationDtos.CreateNotificationRecipientRequest;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationRecipientResponse;
import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import com.example.ticketandnotification.application.usecase.NotificationRecipientUseCase;
import com.example.ticketandnotification.model.NotificationModel;
import com.example.ticketandnotification.model.NotificationRecipientId;
import com.example.ticketandnotification.model.NotificationRecipientModel;
import com.example.ticketandnotification.repository.NotificationRecipientRepository;
import com.example.ticketandnotification.repository.NotificationRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class NotificationRecipientService implements NotificationRecipientUseCase {
    private static final UUID EMPTY_ID = new UUID(0, 0);
    private final NotificationRecipientRepository recipients;
    private final NotificationRepository notifications;
    private final ApplicationEventPublisher events;

    public NotificationRecipientService(
            NotificationRecipientRepository recipients,
            NotificationRepository notifications,
            ApplicationEventPublisher events) {
        this.recipients = recipients;
        this.notifications = notifications;
        this.events = events;
    }

    @Override public List<NotificationRecipientResponse> getAll() {
        return recipients.findAll().stream().map(NotificationRecipientResponse::from).toList();
    }

    @Override public List<NotificationRecipientResponse> getByNotification(UUID notificationId) {
        requireId(notificationId, "A valid notification id is required.");
        return recipients.findByIdNotificationId(notificationId).stream()
                .map(NotificationRecipientResponse::from).toList();
    }

    @Override public List<NotificationRecipientResponse> getByAccount(UUID accountId) {
        requireId(accountId, "A valid account id is required.");
        return recipients.findByIdAccountId(accountId).stream()
                .map(NotificationRecipientResponse::from).toList();
    }

    @Override public NotificationRecipientResponse getById(UUID notificationId, UUID accountId) {
        requireId(notificationId, "Valid notification and account ids are required.");
        requireId(accountId, "Valid notification and account ids are required.");
        return recipients.findById(new NotificationRecipientId(notificationId, accountId))
                .map(NotificationRecipientResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification recipient was not found."));
    }

    @Override
    @Transactional
    public NotificationRecipientResponse create(CreateNotificationRecipientRequest request) {
        validate(request);
        NotificationModel notification = findNotification(request.notificationId());
        NotificationRecipientModel recipient = new NotificationRecipientModel(
                request.notificationId(), request.accountId());
        recipient.setNotification(notification);
        NotificationRecipientModel saved = recipients.save(recipient);
        publishAfterCommit(request.accountId(), notification);
        return NotificationRecipientResponse.from(saved);
    }

    @Override
    @Transactional
    public int createBatch(List<CreateNotificationRecipientRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw badRequest("Notification recipient collection cannot be empty.");
        }
        requests.forEach(this::validate);

        List<UUID> notificationIds = requests.stream()
                .map(CreateNotificationRecipientRequest::notificationId).distinct().toList();
        Map<UUID, NotificationModel> byId = notifications.findAllById(notificationIds).stream()
                .collect(Collectors.toMap(NotificationModel::getNotificationId, Function.identity()));
        for (UUID id : notificationIds) {
            if (!byId.containsKey(id)) throw notificationNotFound();
        }

        List<NotificationRecipientModel> items = requests.stream()
                .map(request -> {
                    NotificationRecipientModel recipient = new NotificationRecipientModel(
                            request.notificationId(), request.accountId());
                    recipient.setNotification(byId.get(request.notificationId()));
                    return recipient;
                }).toList();
        List<NotificationRecipientModel> saved = recipients.saveAll(items);
        saved.forEach(recipient ->
                publishAfterCommit(recipient.getAccountId(), byId.get(recipient.getNotificationId())));
        return saved.size();
    }

    private void publishAfterCommit(UUID accountId, NotificationModel notification) {
        events.publishEvent(new NotificationRecipientCreatedEvent(
                accountId, NotificationResponse.from(notification)));
    }

    private NotificationModel findNotification(UUID notificationId) {
        return notifications.findById(notificationId).orElseThrow(
                NotificationRecipientService::notificationNotFound);
    }

    private void validate(CreateNotificationRecipientRequest request) {
        if (request == null) throw badRequest("Notification recipient is required.");
        requireId(request.notificationId(), "A valid notification id is required.");
        requireId(request.accountId(), "A valid recipient account id is required.");
        if (recipients.existsById(new NotificationRecipientId(
                request.notificationId(), request.accountId()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Notification recipient association already exists.");
        }
    }

    private static void requireId(UUID id, String message) {
        if (id == null || EMPTY_ID.equals(id)) throw badRequest(message);
    }

    private static ResponseStatusException notificationNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification was not found.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
