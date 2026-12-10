package com.example.ticketandnotification.application.dto;

import com.example.shared.enums.ETicketType;
import com.example.ticketandnotification.model.TicketMediaModel;
import com.example.ticketandnotification.model.TicketModel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class TicketDtos {
    private TicketDtos() { }

    public record CreateTicketRequest(
            @NotNull UUID accountId,
            @NotBlank @Size(max = 255) String content,
            ETicketType type) {
        public CreateTicketRequest {
            if (type == null) type = ETicketType.Feedback;
        }
    }

    public record UpdateTicketRequest(
            @NotNull UUID ticketId,
            @NotNull UUID accountId,
            @NotBlank @Size(max = 255) String content,
            @NotNull ETicketType type,
            boolean isResolved) { }

    public record CustomerContractEndRequest(
            @NotNull UUID contractId,
            @NotBlank String action,
            @Size(max = 255) String message) { }

    public record TicketResponse(
            UUID ticketId,
            UUID ticketAccountId,
            String ticketContent,
            ETicketType ticketType,
            boolean ticketIsResolved,
            LocalDateTime ticketCreatedAt,
            LocalDateTime ticketUpdatedAt,
            List<TicketMediaResponse> ticketMedias) {
        public static TicketResponse from(TicketModel ticket) {
            return new TicketResponse(
                    ticket.getTicketId(),
                    ticket.getTicketAccountId(),
                    ticket.getTicketContent(),
                    ticket.getTicketType(),
                    ticket.isTicketIsResolved(),
                    ticket.getTicketCreatedAt(),
                    ticket.getTicketUpdatedAt(),
                    ticket.getTicketMedias().stream().map(TicketMediaResponse::from).toList());
        }
    }

    public record TicketMediaResponse(
            Integer ticketMediaId,
            UUID ticketMediaTicketId,
            String ticketMediaImageUrl) {
        public static TicketMediaResponse from(TicketMediaModel media) {
            return new TicketMediaResponse(
                    media.getTicketMediaId(),
                    media.getTicketMediaTicketId(),
                    media.getTicketMediaImageUrl());
        }
    }

    public record CreateTicketMediaRequest(
            @NotNull UUID ticketId,
            @NotBlank @Size(max = 36_000_000) String imageUrl) { }

    public record UpdateTicketMediaRequest(
            @NotNull @jakarta.validation.constraints.Positive Integer ticketMediaId,
            @NotNull UUID ticketId,
            @NotBlank @Size(max = 36_000_000) String imageUrl) { }
}
