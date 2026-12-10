package com.example.ticketandnotification.application.usecase;

import com.example.shared.enums.ETicketType;
import com.example.ticketandnotification.application.dto.TicketDtos.CreateTicketRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.CustomerContractEndRequest;
import com.example.ticketandnotification.application.dto.TicketDtos.TicketResponse;
import com.example.ticketandnotification.application.dto.TicketDtos.UpdateTicketRequest;
import java.util.List;
import java.util.UUID;

public interface TicketUseCase {
    List<TicketResponse> getAll();
    TicketResponse getById(UUID id);
    List<TicketResponse> getByIds(List<UUID> ids);
    List<TicketResponse> getByAccount(UUID accountId);
    List<TicketResponse> getByType(ETicketType type);
    List<TicketResponse> getByResolution(boolean resolved);
    String getContent(UUID id);
    TicketResponse create(CreateTicketRequest request);
    int createBatch(List<CreateTicketRequest> requests);
    TicketResponse update(UpdateTicketRequest request);
    int updateBatch(List<UpdateTicketRequest> requests);
    TicketResponse createCustomerContractEndRequest(CustomerContractEndRequest request, UUID accountId);
}
