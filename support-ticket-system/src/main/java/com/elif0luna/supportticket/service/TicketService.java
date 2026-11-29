package com.elif0luna.supportticket.service;

import com.elif0luna.supportticket.dto.ticket.CreateTicketRequest;
import com.elif0luna.supportticket.dto.ticket.TicketResponse;
import java.util.List;
import com.elif0luna.supportticket.dto.ticket.UpdateTicketStatusRequest;
import com.elif0luna.supportticket.dto.ticket.AssignTicketRequest;

public interface TicketService {
    TicketResponse createTicket(CreateTicketRequest request);
    List<TicketResponse> getAllTickets();
    TicketResponse getTicketById(Long id);
    List<TicketResponse> getMyTickets(Long userId);
    TicketResponse updateStatus(Long id, UpdateTicketStatusRequest request);
    TicketResponse assignTicket(Long id, AssignTicketRequest request);
    void cancelTicket(Long id);
}
