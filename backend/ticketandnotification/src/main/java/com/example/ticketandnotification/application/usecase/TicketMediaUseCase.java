package com.example.ticketandnotification.application.usecase;

import com.example.ticketandnotification.application.dto.TicketDtos.CreateTicketMediaRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketMediaResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketMediaRequest;
import java.util.List;
import java.util.UUID;

public interface TicketMediaUseCase {
    List<TicketMediaResponse> getAll();
    TicketMediaResponse getById(Integer id);
    List<TicketMediaResponse> getByIds(List<Integer> ids);
    List<TicketMediaResponse> getByTicket(UUID ticketId);
    TicketMediaResponse create(CreateTicketMediaRequest request);
    int createBatch(List<CreateTicketMediaRequest> requests);
    TicketMediaResponse update(UpdateTicketMediaRequest request);
    int updateBatch(List<UpdateTicketMediaRequest> requests);
    int deleteByTicket(UUID ticketId);
}
