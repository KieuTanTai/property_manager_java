package com.example.ticketandnotification.repository;

import com.example.shared.enums.ETicketType;
import com.example.ticketandnotification.model.TicketModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<TicketModel, UUID> {
    List<TicketModel> findByTicketAccountId(UUID accountId);
    List<TicketModel> findByTicketType(ETicketType type);
    List<TicketModel> findByTicketIsResolved(boolean resolved);

    @Query("select ticket.ticketContent from TicketModel ticket where ticket.ticketId = :ticketId")
    Optional<String> findContentById(@Param("ticketId") UUID ticketId);
}
