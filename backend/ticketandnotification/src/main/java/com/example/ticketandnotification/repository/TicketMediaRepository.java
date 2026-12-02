package com.example.ticketandnotification.repository;

import com.example.ticketandnotification.model.TicketMediaModel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketMediaRepository extends JpaRepository<TicketMediaModel, Integer> {
    List<TicketMediaModel> findByTicketMediaTicketId(java.util.UUID ticketId);
    int deleteByTicketMediaTicketId(java.util.UUID ticketId);
}
