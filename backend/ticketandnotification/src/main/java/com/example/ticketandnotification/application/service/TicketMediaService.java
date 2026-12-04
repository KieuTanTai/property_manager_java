package com.example.ticketandnotification.application.service;

import com.example.ticketandnotification.application.usecase.TicketMediaUseCase;
import com.example.ticketandnotification.application.dto.TicketDtos.CreateTicketMediaRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketMediaResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketMediaRequest;
import com.example.ticketandnotification.model.TicketMediaModel;
import com.example.ticketandnotification.repository.TicketMediaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class TicketMediaService implements TicketMediaUseCase {
    private static final UUID EMPTY_ID = new UUID(0, 0);
    private final TicketMediaRepository media;

    public TicketMediaService(TicketMediaRepository media) {
        this.media = media;
    }

    @Override public List<TicketMediaResponse> getAll() {
        return media.findAll().stream().map(TicketMediaResponse::from).toList();
    }

    @Override public TicketMediaResponse getById(Integer id) {
        return media.findById(id).map(TicketMediaResponse::from)
                .orElseThrow(() -> notFound());
    }

    @Override public List<TicketMediaResponse> getByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw badRequest("At least one valid ticket media id is required.");
        }
        return media.findAllById(ids).stream().map(TicketMediaResponse::from).toList();
    }

    @Override public List<TicketMediaResponse> getByTicket(UUID ticketId) {
        requireTicketId(ticketId);
        return media.findByTicketMediaTicketId(ticketId).stream()
                .map(TicketMediaResponse::from).toList();
    }

    @Override
    @Transactional
    public TicketMediaResponse create(CreateTicketMediaRequest request) {
        requireTicketId(request.ticketId());
        return TicketMediaResponse.from(media.save(
                new TicketMediaModel(request.ticketId(), request.imageUrl())));
    }

    @Override
    @Transactional
    public int createBatch(List<CreateTicketMediaRequest> requests) {
        requireItems(requests);
        List<TicketMediaModel> items = requests.stream().map(request -> {
            requireTicketId(request.ticketId());
            return new TicketMediaModel(request.ticketId(), request.imageUrl());
        }).toList();
        return media.saveAll(items).size();
    }

    @Override
    @Transactional
    public TicketMediaResponse update(UpdateTicketMediaRequest request) {
        requirePositiveId(request.ticketMediaId());
        requireTicketId(request.ticketId());
        if (!media.existsById(request.ticketMediaId())) throw notFound();
        return TicketMediaResponse.from(media.save(new TicketMediaModel(
                request.ticketMediaId(), request.ticketId(), request.imageUrl())));
    }

    @Override
    @Transactional
    public int updateBatch(List<UpdateTicketMediaRequest> requests) {
        requireItems(requests);
        for (UpdateTicketMediaRequest request : requests) {
            requirePositiveId(request.ticketMediaId());
            requireTicketId(request.ticketId());
            if (!media.existsById(request.ticketMediaId())) throw notFound();
        }
        return media.saveAll(requests.stream().map(request -> new TicketMediaModel(
                request.ticketMediaId(), request.ticketId(), request.imageUrl())).toList()).size();
    }

    @Override
    @Transactional
    public int deleteByTicket(UUID ticketId) {
        requireTicketId(ticketId);
        return media.deleteByTicketMediaTicketId(ticketId);
    }

    private static void requireItems(List<?> requests) {
        if (requests == null || requests.isEmpty()) {
            throw badRequest("Ticket media collection cannot be empty.");
        }
        if (requests.stream().anyMatch(java.util.Objects::isNull)) {
            throw badRequest("Ticket media collection cannot contain null values.");
        }
    }

    private static void requireTicketId(UUID id) {
        if (id == null || EMPTY_ID.equals(id)) {
            throw badRequest("A valid ticket id is required.");
        }
    }

    private static void requirePositiveId(Integer id) {
        if (id == null || id <= 0) throw badRequest("A valid ticket media id is required.");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket media was not found.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
