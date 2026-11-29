package com.elif0luna.supportticket.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import com.elif0luna.supportticket.service.TicketService;
import com.elif0luna.supportticket.dto.ticket.AssignTicketRequest;
import com.elif0luna.supportticket.dto.ticket.CreateTicketRequest;
import com.elif0luna.supportticket.dto.ticket.TicketResponse;
import com.elif0luna.supportticket.dto.ticket.UpdateTicketStatusRequest;
import com.elif0luna.supportticket.enums.TicketStatus;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import com.elif0luna.supportticket.repository.TicketRepository;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.repository.CategoryRepository;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.model.Category;
import com.elif0luna.supportticket.model.Ticket;
import com.elif0luna.supportticket.exception.InvalidTicketStatusException;
import com.elif0luna.supportticket.exception.InvalidTicketAssignmentException;
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.mapper.TicketMapper;

@Service 
public class TicketServiceImpl implements TicketService {
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TicketMapper ticketMapper;

    public TicketServiceImpl(TicketRepository ticketRepository, UserRepository userRepository,
            CategoryRepository categoryRepository, TicketMapper ticketMapper) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.ticketMapper = ticketMapper;
    }

    private User findUserOrThrow(Long id){
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private Category findCategoryOrThrow(Long id){
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private Ticket findTicketOrThrow(Long id){
        return ticketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
    }

    @Override
    public TicketResponse createTicket(CreateTicketRequest request) {
        User user = findUserOrThrow(request.getCreatedById());
        Category category = findCategoryOrThrow(request.getCategoryId());
        if(!category.getActive()){
            throw new IllegalArgumentException("Cannot create ticket in an inactive category: " + category.getName());
        }
        Ticket ticket = ticketMapper.toEntity(request, category, user);
        ticket.setTicketNumber(generateTicketNumber());
        Ticket savedTicket= ticketRepository.save(ticket);
        return ticketMapper.toResponse(savedTicket); 
    }

    private String generateTicketNumber() {
        Long count=ticketRepository.count();
        return "INC-" + (1000001 +count);
    }

    @Override
    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAll().stream().map(ticketMapper::toResponse).toList();
    }

    @Override
    public TicketResponse getTicketById(Long id) {
        Ticket ticket = findTicketOrThrow(id);
        return ticketMapper.toResponse(ticket);
    }

    @Override
    public List<TicketResponse> getMyTickets(Long userId) {
        findUserOrThrow(userId);
        return ticketRepository.findByCreatedById(userId).stream().map(ticketMapper::toResponse).toList();
    }

    @Override
    public TicketResponse updateStatus(Long id, UpdateTicketStatusRequest request) {
        Ticket ticket = findTicketOrThrow(id);
        request.validateStatusTransition(ticket.getStatus());
        ticket.setStatus(request.getStatus());
        Ticket updatedTicket = ticketRepository.save(ticket);
        return ticketMapper.toResponse(updatedTicket);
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
        return ticketMapper.toResponse(updatedTicket);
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

}
