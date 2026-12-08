package com.example.ticketandnotification.model;

import com.example.shared.model.helper.ImageDataUriGuard;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "ticket_media")
public class TicketMediaModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_media_id")
    private Integer ticketMediaId;

    @Column(name = "ticket_media_ticket_id", nullable = false)
    private java.util.UUID ticketMediaTicketId;

    @NotBlank
    @Size(max = 36_000_000)
    @Column(name = "ticket_media_image_url", nullable = false, columnDefinition = "LONGTEXT")
    private String ticketMediaImageUrl;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_media_ticket_id", insertable = false, updatable = false)
    private TicketModel ticket;

    protected TicketMediaModel() { }

    public TicketMediaModel(java.util.UUID ticketId, String imageUrl) {
        ticketMediaTicketId = ticketId;
        ticketMediaImageUrl = ImageDataUriGuard.required(imageUrl, 300 * 1024, "imageUrl");
    }

    public TicketMediaModel(Integer id, java.util.UUID ticketId, String imageUrl) {
        ticketMediaId = id;
        ticketMediaTicketId = ticketId;
        ticketMediaImageUrl = ImageDataUriGuard.required(imageUrl, 300 * 1024, "imageUrl");
    }

    public Integer getTicketMediaId() { return ticketMediaId; }
    public java.util.UUID getTicketMediaTicketId() { return ticketMediaTicketId; }
    public String getTicketMediaImageUrl() { return ticketMediaImageUrl; }
    public void setTicketMediaTicketId(java.util.UUID value) { ticketMediaTicketId = value; }
    public void setTicketMediaImageUrl(String value) { ticketMediaImageUrl = ImageDataUriGuard.required(value, 300 * 1024, "imageUrl"); }
    public void setTicket(TicketModel ticket) { this.ticket = ticket; }
}
