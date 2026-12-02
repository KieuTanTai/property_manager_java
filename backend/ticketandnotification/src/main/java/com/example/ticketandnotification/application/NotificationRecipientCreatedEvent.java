package com.example.ticketandnotification.application;

import com.example.ticketandnotification.application.dto.NotificationDtos.NotificationResponse;
import java.util.UUID;

public record NotificationRecipientCreatedEvent(UUID accountId, NotificationResponse notification) { }
