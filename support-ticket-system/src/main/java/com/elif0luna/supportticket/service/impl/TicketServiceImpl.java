package com.elif0luna.supportticket.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import com.elif0luna.supportticket.service.TicketService;
import com.elif0luna.supportticket.dto.ticket.AssignTicketRequest;
import com.elif0luna.supportticket.dto.ticket.CreateTicketRequest;
import com.elif0luna.supportticket.dto.ticket.TicketResponse;
import com.elif0luna.supportticket.dto.ticket.UpdateTicketStatusRequest;
import com.elif0luna.supportticket.enums.TicketStatus;
import com.elif0luna.supportticket.exception.CategoryNotFoundException;
import com.elif0luna.supportticket.exception.TicketNotFoundExcecption;
import com.elif0luna.supportticket.exception.UserNotFoundException;
import com.elif0luna.supportticket.repository.TicketRepository;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.repository.CategoryRepository;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.model.Category;
import com.elif0luna.supportticket.model.Ticket;
import com.elif0luna.supportticket.exception.InvalidTicketStatusException;
import com.elif0luna.supportticket.exception.InvalidTicketAssignmentException;
import com.elif0luna.supportticket.enums.UserRole;

@Service 
public class TicketServiceImpl implements TicketService {
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;

    public TicketServiceImpl(TicketRepository ticketRepository, UserRepository userRepository,
            CategoryRepository categoryRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
    }

    private User findUserOrThrow(Long id){
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
    }

    private Category findCategoryOrThrow(Long id){
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException("Category not found with id: " + id));
    }

    private Ticket findTicketOrThrow(Long id){
        return ticketRepository.findById(id).orElseThrow(() -> new TicketNotFoundExcecption("Ticket not found with id: " + id));
    }

    @Override
    public TicketResponse createTicket(CreateTicketRequest request) {
        User user = findUserOrThrow(request.getCreatedById());
        Category category = findCategoryOrThrow(request.getCategoryId());
        if(!category.getActive()){
            throw new IllegalArgumentException("Cannot create ticket in an inactive category: " + category.getName());
        }
        Ticket ticket= new Ticket();
        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setPriority(request.getPriority());
        ticket.setCatgory(category);
        ticket.setCreatedBy(user);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setTicketNumber(generateTicketNumber());
        Ticket savedTicket= ticketRepository.save(ticket);
        return mapToResponse(savedTicket); 
    }

    private String generateTicketNumber() {
        Long count=ticketRepository.count();
        return "INC-" + (1000001 +count);
    }

    @Override
    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAll().stream().map(this::mapToResponse).toList();
    }

    @Override
    public TicketResponse getTicketById(Long id) {
        Ticket ticket = findTicketOrThrow(id);
        return mapToResponse(ticket);
    }

    @Override
    public List<TicketResponse> getMyTickets(Long userId) {
        findUserOrThrow(userId);
        return ticketRepository.findByCreatedById(userId).stream().map(this::mapToResponse).toList();
    }

    @Override
    public TicketResponse updateStatus(Long id, UpdateTicketStatusRequest request) {
        Ticket ticket = findTicketOrThrow(id);
        validateStatusTransition(ticket.getStatus(), request.getStatus());
        ticket.setStatus(request.getStatus());
        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
    }

    @Override
    public TicketResponse assignTicket(Long id, AssignTicketRequest request) {
        Ticket ticket = findTicketOrThrow(id);
        User supportUser = findUserOrThrow(request.getSupportUserId());
        if (supportUser.getRole() != UserRole.SUPPORT) {
            throw new InvalidTicketAssignmentException("User with id " + supportUser.getId() + " is not a support user.");
        }
        if (supportUser.getStatus().name().equals("INACTIVE")){
            throw new InvalidTicketAssignmentException("User with id " + supportUser.getId() + " is inactive.");
        }
        if (ticket.getStatus()== TicketStatus.CLOSED || ticket.getStatus()== TicketStatus.CANCELLED){
            throw new InvalidTicketAssignmentException("Cannot assign a closed or cancelled ticket.");
        }
        ticket.setAssignedTo(supportUser);
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.ASSIGNED);
        }
        Ticket updatedTicket = ticketRepository.save(ticket);
        return mapToResponse(updatedTicket);
    }

    @Override
    public void cancelTicket(Long id) {
        Ticket ticket =findTicketOrThrow(id);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new InvalidTicketStatusException("Cannot cancel a closed or already cancelled ticket.");
        }
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new InvalidTicketStatusException("Ticket is already cancelled.");
        }
        ticket.setStatus(TicketStatus.CANCELLED);
        ticketRepository.save(ticket);
    }

    private void validateStatusTransition(TicketStatus current, TicketStatus next) {
        if (current == TicketStatus.CLOSED) {
            throw new InvalidTicketStatusException("Cannot change status of a closed ticket.");
        }
        if (current == TicketStatus.CANCELLED){
            throw new InvalidTicketStatusException("Cannot change status of a cancelled ticket.");
        }
        if (current == TicketStatus.OPEN && next != TicketStatus.ASSIGNED && next != TicketStatus.CANCELLED) {
            throw new InvalidTicketStatusException("Open ticket can only be assigned or cancelled.");
        }
        if (current == TicketStatus.ASSIGNED && next != TicketStatus.CANCELLED && next != TicketStatus.IN_PROGRESS) {
            throw new InvalidTicketStatusException("Assigned ticket can only be moved to In Progress or Cancelled.");
        }
        if (current == TicketStatus.IN_PROGRESS && next != TicketStatus.WAITING_FOR_USER && next != TicketStatus.RESOLVED) {
            throw new InvalidTicketStatusException("In Progress ticket can only be moved to Resolved or Waiting for User.");
        }
        if (current == TicketStatus.WAITING_FOR_USER && next != TicketStatus.IN_PROGRESS) {
            throw new InvalidTicketStatusException("Waiting for User ticket can only be moved to In Progress");
        }
        if (current == TicketStatus.RESOLVED && next != TicketStatus.CLOSED && next != TicketStatus.IN_PROGRESS) {
            throw new InvalidTicketStatusException("Resolved ticket can only be moved to Closed or In Progress.");
        }
    }

    private TicketResponse mapToResponse(Ticket ticket) {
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

    
}
