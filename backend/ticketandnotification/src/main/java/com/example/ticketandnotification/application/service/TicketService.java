package com.example.ticketandnotification.application.service;

import com.example.shared.enums.ETicketType;
import com.example.ticketandnotification.application.usecase.TicketUseCase;
import com.example.ticketandnotification.application.dto.TicketDtos.CreateTicketRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.CustomerContractEndRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketRequest;
import com.example.ticketandnotification.model.TicketModel;
import com.example.ticketandnotification.repository.TicketRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.ticketandnotification.messaging.TicketLifecycleEvent;

@Service
@Transactional(readOnly = true)
public class TicketService implements TicketUseCase {
    private static final UUID EMPTY_ID = new UUID(0, 0);
    private final TicketRepository tickets;
    private final ApplicationEventPublisher events;

    public TicketService(TicketRepository tickets) {
        this(tickets, event -> { });
    }

    @Autowired
    public TicketService(TicketRepository tickets, ApplicationEventPublisher events) {
        this.tickets = tickets;
        this.events = events;
    }

    @Override public List<TicketResponse> getAll() {
        return tickets.findAll().stream().map(TicketResponse::from).toList();
    }

    @Override public TicketResponse getById(UUID id) {
        return tickets.findById(id)
                .map(TicketResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket was not found."));
    }

    @Override public List<TicketResponse> getByIds(List<UUID> ids) {
        requireIds(ids, "At least one valid ticket id is required.");
        return tickets.findAllById(ids).stream().map(TicketResponse::from).toList();
    }

    @Override public List<TicketResponse> getByAccount(UUID accountId) {
        requireId(accountId, "A valid account id is required.");
        return tickets.findByTicketAccountId(accountId).stream().map(TicketResponse::from).toList();
    }

    @Override public List<TicketResponse> getByType(ETicketType type) {
        if (type == null) throw badRequest("Ticket type is invalid.");
        return tickets.findByTicketType(type).stream().map(TicketResponse::from).toList();
    }

    @Override public List<TicketResponse> getByResolution(boolean resolved) {
        return tickets.findByTicketIsResolved(resolved).stream().map(TicketResponse::from).toList();
    }

    @Override public String getContent(UUID id) {
        return tickets.findContentById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ticket was not found."));
    }

    @Override
    @Transactional
    public TicketResponse create(CreateTicketRequest request) {
        requireId(request.accountId(), "A valid account id is required.");
        TicketModel saved = tickets.save(new TicketModel(request.accountId(), request.content(), request.type()));
        publishCreated(saved);
        return TicketResponse.from(saved);
    }

    @Override
    @Transactional
    public int createBatch(List<CreateTicketRequest> requests) {
        requireItems(requests, "Ticket collection cannot be empty.");
        List<TicketModel> items = requests.stream()
                .map(request -> {
                    requireId(request.accountId(), "A valid account id is required.");
                    return new TicketModel(request.accountId(), request.content(), request.type());
                }).toList();
        List<TicketModel> saved = tickets.saveAll(items);
        saved.forEach(this::publishCreated);
        return saved.size();
    }

    @Override
    @Transactional
    public TicketResponse update(UpdateTicketRequest request) {
        requireId(request.ticketId(), "A valid ticket id is required.");
        requireId(request.accountId(), "A valid account id is required.");
        TicketModel ticket = findForUpdate(request.ticketId());
        apply(ticket, request);
        TicketModel saved = tickets.save(ticket);
        publishUpdated(saved);
        return TicketResponse.from(saved);
    }

    @Override
    @Transactional
    public int updateBatch(List<UpdateTicketRequest> requests) {
        requireItems(requests, "Ticket collection cannot be empty.");
        List<TicketModel> updates = requests.stream().map(request -> {
            requireId(request.ticketId(), "A valid ticket id is required.");
            requireId(request.accountId(), "A valid account id is required.");
            TicketModel ticket = findForUpdate(request.ticketId());
            apply(ticket, request);
            return ticket;
        }).toList();
        List<TicketModel> saved = tickets.saveAll(updates);
        saved.forEach(this::publishUpdated);
        return saved.size();
    }

    @Override
    @Transactional
    public TicketResponse createCustomerContractEndRequest(
            CustomerContractEndRequest request, UUID accountId) {
        requireId(accountId, "A valid authenticated account id is required.");
        requireId(request.contractId(), "A valid contract id is required.");
        if (!"Cancel".equals(request.action()) && !"Terminate".equals(request.action())) {
            throw badRequest("Contract request action must be Cancel or Terminate.");
        }

        String actionText = "Terminate".equals(request.action())
                ? "yêu cầu chấm dứt hợp đồng" : "yêu cầu hủy hợp đồng";
        String reason = request.message() == null ? "" : request.message().trim();
        String content = request.contractId() + " - " + actionText + " \nlý do: " + reason;
        if (content.length() > 255) {
            throw badRequest("Lý do yêu cầu quá dài.");
        }

        TicketModel ticket = tickets.save(new TicketModel(accountId, content, ETicketType.Complaint));
        publishCreated(ticket);
        return TicketResponse.from(ticket);
    }

    private void publishCreated(TicketModel ticket) {
        events.publishEvent(TicketLifecycleEvent.created(ticket.getTicketId(), ticket.getTicketAccountId(),
                ticket.getTicketType().name(), ticket.isTicketIsResolved()));
    }

    private void publishUpdated(TicketModel ticket) {
        events.publishEvent(TicketLifecycleEvent.updated(ticket.getTicketId(), ticket.getTicketAccountId(),
                ticket.getTicketType().name(), ticket.isTicketIsResolved()));
    }

    private TicketModel findForUpdate(UUID id) {
        return tickets.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Ticket was not found."));
    }

    private static void apply(TicketModel ticket, UpdateTicketRequest request) {
        ticket.setTicketAccountId(request.accountId());
        ticket.setTicketContent(request.content());
        ticket.setTicketType(request.type());
        ticket.setTicketIsResolved(request.isResolved());
    }

    private static void requireId(UUID value, String message) {
        if (value == null || EMPTY_ID.equals(value)) throw badRequest(message);
    }

    private static void requireIds(List<UUID> values, String message) {
        requireItems(values, message);
        values.forEach(value -> requireId(value, message));
    }

    private static void requireItems(List<?> values, String message) {
        if (values == null || values.isEmpty()) throw badRequest(message);
        if (values.stream().anyMatch(java.util.Objects::isNull)) {
            throw badRequest("Ticket collection cannot contain null values.");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
