package com.example.ticketandnotification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class NotificationRecipientId implements Serializable {
    @Column(name = "nr_notification_id", nullable = false)
    private UUID notificationId;

    @Column(name = "nr_account_id", nullable = false)
    private UUID accountId;

    protected NotificationRecipientId() { }

    public NotificationRecipientId(UUID notificationId, UUID accountId) {
        this.notificationId = notificationId;
        this.accountId = accountId;
    }

    public UUID getNotificationId() { return notificationId; }
    public UUID getAccountId() { return accountId; }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof NotificationRecipientId that)) return false;
        return Objects.equals(notificationId, that.notificationId) && Objects.equals(accountId, that.accountId);
    }

    @Override public int hashCode() { return Objects.hash(notificationId, accountId); }
}
