package com.elif0luna.supportticket.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.elif0luna.supportticket.model.Ticket;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Ticket findByTicketNumber(String ticketNumber);
    List<Ticket> findByCreatedById(Long userId);
    List<Ticket> findByAssignedToId(Long userId);
    Optional<Ticket> findByIdAndCreatedById(Long ticketId, Long userId);
    Optional<Ticket> findByIdAndAssignedToId(Long ticketId, Long userId);

    @Query("select t from Ticket t where t.createdBy.id = :userId or t.assignedTo.id = :userId")
    List<Ticket> findVisibleToEmployee(@Param("userId") Long userId);

    @Query("select t from Ticket t where t.id = :ticketId and (t.createdBy.id = :userId or t.assignedTo.id = :userId)")
    Optional<Ticket> findByIdVisibleToEmployee(@Param("ticketId") Long ticketId, @Param("userId") Long userId);
}
