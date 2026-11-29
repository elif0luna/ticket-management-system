package com.elif0luna.supportticket.mapper;

import org.springframework.stereotype.Component;

import com.elif0luna.supportticket.dto.ticket.CreateTicketRequest;
import com.elif0luna.supportticket.dto.ticket.TicketResponse;
import com.elif0luna.supportticket.enums.TicketStatus;
import com.elif0luna.supportticket.model.Ticket;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.model.Category;

@Component 
public class TicketMapper {
    public TicketResponse toResponse(Ticket ticket) {
        TicketResponse response = new TicketResponse();
        response.setId(ticket.getId());
        response.setTicketNumber(ticket.getTicketNumber());
        response.setTitle(ticket.getTitle());
        response.setDescription(ticket.getDescription());
        response.setPriority(ticket.getPriority());
        response.setStatus(ticket.getStatus());
        response.setCategoryId(ticket.getCatgory().getId());
        response.setCategoryName(ticket.getCatgory().getName());
        response.setCreatedById(ticket.getCreatedBy().getId());
        response.setCreatedByName(ticket.getCreatedBy().getFirstName()+" "+ticket.getCreatedBy().getLastName());
        if (ticket.getAssignedTo() != null) {
            response.setAssignedToId(ticket.getAssignedTo().getId());
            response.setAssignedToName(ticket.getAssignedTo().getFirstName()+" "+ticket.getAssignedTo().getLastName());
        }
        response.setCreatedAt(ticket.getCreatedAt());
        response.setUpdatedAt(ticket.getUpdatedAt());
        return response;
    }

    public Ticket toEntity(CreateTicketRequest request, Category category, User user){
        Ticket ticket= new Ticket();
        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setPriority(request.getPriority());
        ticket.setCatgory(category);
        ticket.setCreatedBy(user);
        ticket.setStatus(TicketStatus.OPEN);
        return ticket;
    }
}
