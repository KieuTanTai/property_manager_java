package com.example.ticketandnotification.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "notification_recipient")
public class NotificationRecipientModel {
    @EmbeddedId
    private NotificationRecipientId id;

    @JsonIgnore
    @MapsId("notificationId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nr_notification_id", nullable = false)
    private NotificationModel notification;

    protected NotificationRecipientModel() { }

    public NotificationRecipientModel(UUID notificationId, UUID accountId) {
        this.id = new NotificationRecipientId(notificationId, accountId);
    }

    public NotificationRecipientId getId() { return id; }
    public UUID getNotificationId() { return id == null ? null : id.getNotificationId(); }
    public UUID getAccountId() { return id == null ? null : id.getAccountId(); }
    public void setNotification(NotificationModel notification) { this.notification = notification; }
}
