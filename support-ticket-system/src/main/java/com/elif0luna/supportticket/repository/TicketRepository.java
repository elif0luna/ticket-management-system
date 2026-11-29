package com.elif0luna.supportticket.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.elif0luna.supportticket.model.Ticket;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Ticket findByTicketNumber(String ticketNumber);
    List<Ticket> findByCreatedById(Long userId);
}
