package com.example.ticketandnotification.model;

import com.example.shared.enums.ENotificationType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "notification")
public class NotificationModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "notification_id")
    private UUID notificationId;

    @Column(name = "notification_sender_account_id", nullable = false)
    private UUID notificationSenderAccountId;

    @Convert(converter = NotificationTypeConverter.class)
    @Column(name = "notification_type", nullable = false, length = 30)
    private ENotificationType notificationType = ENotificationType.Other;

    @NotBlank
    @Size(max = 255)
    @Column(name = "notification_content", nullable = false, length = 255)
    private String notificationContent;

    @Column(name = "notification_is_read", nullable = false)
    private boolean notificationIsRead;

    @Column(name = "notification_created_at", insertable = false, updatable = false)
    private LocalDateTime notificationCreatedAt = LocalDateTime.now();

    @Column(name = "notification_updated_at", insertable = false, updatable = false)
    private LocalDateTime notificationUpdatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "notification", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<NotificationRecipientModel> notificationRecipients = new ArrayList<>();

    protected NotificationModel() { }

    public NotificationModel(UUID senderAccountId, String content, ENotificationType type) {
        this.notificationSenderAccountId = senderAccountId;
        this.notificationContent = content;
        this.notificationType = type == null ? ENotificationType.Other : type;
    }

    public NotificationModel(UUID id, UUID senderAccountId, ENotificationType type, String content, boolean isRead) {
        this.notificationId = id;
        this.notificationSenderAccountId = senderAccountId;
        this.notificationType = type;
        this.notificationContent = content;
        this.notificationIsRead = isRead;
    }

    public UUID getNotificationId() { return notificationId; }
    public UUID getNotificationSenderAccountId() { return notificationSenderAccountId; }
    public ENotificationType getNotificationType() { return notificationType; }
    public String getNotificationContent() { return notificationContent; }
    public boolean isNotificationIsRead() { return notificationIsRead; }
    public LocalDateTime getNotificationCreatedAt() { return notificationCreatedAt; }
    public LocalDateTime getNotificationUpdatedAt() { return notificationUpdatedAt; }
    public List<NotificationRecipientModel> getNotificationRecipients() { return notificationRecipients; }
    public void setNotificationSenderAccountId(UUID value) { notificationSenderAccountId = value; }
    public void setNotificationType(ENotificationType value) { notificationType = value; }
    public void setNotificationContent(String value) { notificationContent = value; }
    public void setNotificationIsRead(boolean value) { notificationIsRead = value; }
    public void addRecipient(NotificationRecipientModel recipient) {
        notificationRecipients.add(recipient);
        recipient.setNotification(this);
    }
}
