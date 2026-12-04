package com.example.ticketandnotification.presentation.controller;

import com.example.ticketandnotification.application.usecase.TicketMediaUseCase;
import com.example.ticketandnotification.application.dto.TicketDtos.CreateTicketMediaRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketMediaResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketMediaRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/TicketMedia")
public class TicketMediaController {
    private final TicketMediaUseCase media;

    public TicketMediaController(TicketMediaUseCase media) {
        this.media = media;
    }

    @GetMapping public List<TicketMediaResponse> getAll() { return media.getAll(); }
    @GetMapping("/{id}") public TicketMediaResponse getById(@PathVariable Integer id) { return media.getById(id); }
    @GetMapping("/by-ids") public List<TicketMediaResponse> getByIds(@RequestParam List<Integer> ticketMediaIds) {
        return media.getByIds(ticketMediaIds);
    }
    @GetMapping("/by-ticket/{ticketId}") public List<TicketMediaResponse> getByTicket(@PathVariable UUID ticketId) {
        return media.getByTicket(ticketId);
    }

    @PostMapping public TicketMediaResponse create(@Valid @RequestBody CreateTicketMediaRequest request) {
        return media.create(request);
    }
    @PostMapping("/batch") public int createBatch(
            @Valid @RequestBody List<@Valid CreateTicketMediaRequest> requests) {
        return media.createBatch(requests);
    }
    @PutMapping public TicketMediaResponse update(@Valid @RequestBody UpdateTicketMediaRequest request) {
        return media.update(request);
    }
    @PutMapping("/batch") public int updateBatch(
            @Valid @RequestBody List<@Valid UpdateTicketMediaRequest> requests) {
        return media.updateBatch(requests);
    }
}
