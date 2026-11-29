package com.elif0luna.supportticket.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.elif0luna.supportticket.model.Ticket;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Ticket findByTicketNumber(String ticketNumber);
    List<Ticket> findByCreatedById(Long userId);
    List<Ticket> findByAssignedToId(Long userId);
    Optional<Ticket> findByIdAndCreatedById(Long ticketId, Long userId);
    Optional<Ticket> findByIdAndAssignedToId(Long ticketId, Long userId);
}
