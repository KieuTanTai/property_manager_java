package com.example.ticketandnotification.repository;

import com.example.shared.enums.ENotificationType;
import com.example.ticketandnotification.model.NotificationModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationModel, UUID> {
    List<NotificationModel> findByNotificationSenderAccountId(UUID senderId);
    List<NotificationModel> findByNotificationType(ENotificationType type);
    List<NotificationModel> findByNotificationIsRead(boolean read);

    @Query("select distinct n from NotificationModel n join n.notificationRecipients r where r.id.accountId = :accountId")
    List<NotificationModel> findByRecipientAccountId(@Param("accountId") UUID accountId);
}
