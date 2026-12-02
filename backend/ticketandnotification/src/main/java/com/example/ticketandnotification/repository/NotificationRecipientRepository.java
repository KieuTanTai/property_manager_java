package com.example.ticketandnotification.repository;

import com.example.ticketandnotification.model.NotificationRecipientId;
import com.example.ticketandnotification.model.NotificationRecipientModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipientModel, NotificationRecipientId> {
    List<NotificationRecipientModel> findByIdNotificationId(UUID notificationId);
    List<NotificationRecipientModel> findByIdAccountId(UUID accountId);
}
