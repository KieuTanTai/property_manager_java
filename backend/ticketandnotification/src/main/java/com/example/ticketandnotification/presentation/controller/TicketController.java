package com.example.ticketandnotification.presentation.controller;

import com.example.shared.enums.ETicketType;
import com.example.ticketandnotification.application.usecase.TicketUseCase;
import com.example.ticketandnotification.application.dto.TicketDtos.CreateTicketRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.CustomerContractEndRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/Ticket")
public class TicketController {
    private final TicketUseCase tickets;

    public TicketController(TicketUseCase tickets) {
        this.tickets = tickets;
    }

    @GetMapping public List<TicketResponse> getAll() { return tickets.getAll(); }
    @GetMapping("/{id}") public TicketResponse getById(@PathVariable UUID id) { return tickets.getById(id); }
    @GetMapping("/by-ids") public List<TicketResponse> getByIds(@RequestParam List<UUID> ticketIds) {
        return tickets.getByIds(ticketIds);
    }
    @GetMapping("/by-account/{accountId}") public List<TicketResponse> getByAccount(@PathVariable UUID accountId) {
        return tickets.getByAccount(accountId);
    }
    @GetMapping("/by-type/{type}") public List<TicketResponse> getByType(@PathVariable ETicketType type) {
        return tickets.getByType(type);
    }
    @GetMapping("/by-resolution/{resolved}") public List<TicketResponse> getByResolution(@PathVariable boolean resolved) {
        return tickets.getByResolution(resolved);
    }
    @GetMapping("/{id}/content") public String getContent(@PathVariable UUID id) {
        return tickets.getContent(id);
    }

    @PostMapping public TicketResponse create(@Valid @RequestBody CreateTicketRequest request) {
        return tickets.create(request);
    }
    @PostMapping("/batch") public int createBatch(
            @Valid @RequestBody List<@Valid CreateTicketRequest> requests) {
        return tickets.createBatch(requests);
    }
    @PostMapping("/customer-contract-end-request") public TicketResponse createCustomerContractEndRequest(
            @Valid @RequestBody CustomerContractEndRequest request,
            @RequestHeader("X-Authenticated-Account-Id") UUID accountId) {
        return tickets.createCustomerContractEndRequest(request, accountId);
    }
    @PutMapping public TicketResponse update(@Valid @RequestBody UpdateTicketRequest request) {
        return tickets.update(request);
    }
    @PutMapping("/batch") public int updateBatch(
            @Valid @RequestBody List<@Valid UpdateTicketRequest> requests) {
        return tickets.updateBatch(requests);
    }
}
