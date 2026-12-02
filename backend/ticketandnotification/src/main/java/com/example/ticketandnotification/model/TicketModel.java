package com.example.ticketandnotification.model;

import com.example.shared.enums.ETicketType;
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
@Table(name = "ticket")
public class TicketModel {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "ticket_id")
    private UUID ticketId;

    @Column(name = "ticket_account_id", nullable = false)
    private UUID ticketAccountId;

    @NotBlank
    @Size(max = 255)
    @Column(name = "ticket_content", nullable = false, length = 255)
    private String ticketContent;

    @Convert(converter = TicketTypeConverter.class)
    @Column(name = "ticket_type", nullable = false, length = 30)
    private ETicketType ticketType = ETicketType.Feedback;

    @Column(name = "ticket_is_resolved", nullable = false)
    private boolean ticketIsResolved;

    @Column(name = "ticket_created_at", insertable = false, updatable = false)
    private LocalDateTime ticketCreatedAt = LocalDateTime.now();

    @Column(name = "ticket_updated_at", insertable = false, updatable = false)
    private LocalDateTime ticketUpdatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<TicketMediaModel> ticketMedias = new ArrayList<>();

    protected TicketModel() { }

    public TicketModel(UUID accountId, String content, ETicketType type) {
        ticketAccountId = accountId;
        ticketContent = content;
        ticketType = type == null ? ETicketType.Feedback : type;
    }

    public TicketModel(UUID id, UUID accountId, String content, ETicketType type, boolean isResolved) {
        ticketId = id;
        ticketAccountId = accountId;
        ticketContent = content;
        ticketType = type;
        ticketIsResolved = isResolved;
    }

    public UUID getTicketId() { return ticketId; }
    public UUID getTicketAccountId() { return ticketAccountId; }
    public String getTicketContent() { return ticketContent; }
    public ETicketType getTicketType() { return ticketType; }
    public boolean isTicketIsResolved() { return ticketIsResolved; }
    public LocalDateTime getTicketCreatedAt() { return ticketCreatedAt; }
    public LocalDateTime getTicketUpdatedAt() { return ticketUpdatedAt; }
    public List<TicketMediaModel> getTicketMedias() { return ticketMedias; }
    public void setTicketAccountId(UUID value) { ticketAccountId = value; }
    public void setTicketContent(String value) { ticketContent = value; }
    public void setTicketType(ETicketType value) { ticketType = value; }
    public void setTicketIsResolved(boolean value) { ticketIsResolved = value; }
    public void addMedia(TicketMediaModel media) { ticketMedias.add(media); media.setTicket(this); }
}
