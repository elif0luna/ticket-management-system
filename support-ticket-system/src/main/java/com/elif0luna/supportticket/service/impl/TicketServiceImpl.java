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
import com.elif0luna.supportticket.security.CurrentUser;
import com.elif0luna.supportticket.security.CurrentUserProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

@Service 
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {
    private static final Logger logger = LoggerFactory.getLogger(TicketServiceImpl.class);
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TicketMapper ticketMapper;
    private final CurrentUserProvider currentUserProvider;

    public TicketServiceImpl(TicketRepository ticketRepository, UserRepository userRepository,
            CategoryRepository categoryRepository, TicketMapper ticketMapper, CurrentUserProvider currentUserProvider) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.ticketMapper = ticketMapper;
        this.currentUserProvider = currentUserProvider;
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
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        CurrentUser actor = currentUserProvider.get();
        if (actor.role() != UserRole.EMPLOYEE && actor.role() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only employees and admins can create tickets.");
        }
        User user = findUserOrThrow(actor.id());
        Category category = findCategoryOrThrow(request.getCategoryId());
        if(!category.getActive()){
            throw new IllegalArgumentException("Cannot create ticket in an inactive category: " + category.getName());
        }
        request.setTitle(request.getTitle().trim());
        request.setDescription(request.getDescription().trim());
        Ticket ticket = ticketMapper.toEntity(request, category, user);
        ticket.setTicketNumber(generateTicketNumber());
        Ticket savedTicket= ticketRepository.save(ticket);
        logger.info("TICKET_CREATED ticketId={} actorId={}", savedTicket.getId(), actor.id());
        return ticketMapper.toResponse(savedTicket); 
    }

    private String generateTicketNumber() {
        Long count=ticketRepository.count();
        return "INC-" + (1000001 +count);
    }

    @Override
    public List<TicketResponse> getAllTickets() {
        CurrentUser actor = currentUserProvider.get();
        return visibleTickets(actor).stream().map(ticketMapper::toResponse).toList();
    }

    @Override
    public TicketResponse getTicketById(Long id) {
        return ticketMapper.toResponse(findAccessibleTicket(id, currentUserProvider.get()));
    }

    @Override
    public List<TicketResponse> getMyTickets() {
        return getAllTickets();
    }

    @Override
    @Transactional
    public TicketResponse updateStatus(Long id, UpdateTicketStatusRequest request) {
        CurrentUser actor = currentUserProvider.get();
        Ticket ticket = findAccessibleTicket(id, actor);
        if (actor.role() != UserRole.ADMIN && actor.role() != UserRole.SUPPORT) {
            throw new AccessDeniedException("You cannot update this ticket.");
        }
        request.validateStatusTransition(ticket.getStatus());
        ticket.setStatus(request.getStatus());
        Ticket updatedTicket = ticketRepository.save(ticket);
        logger.info("TICKET_STATUS_CHANGED ticketId={} actorId={} status={}", id, actor.id(), request.getStatus());
        return ticketMapper.toResponse(updatedTicket);
    }

    @Override
    @Transactional
    public TicketResponse assignTicket(Long id, AssignTicketRequest request) {
        CurrentUser actor = currentUserProvider.get();
        Ticket ticket = findAccessibleTicket(id, actor);
        if (actor.role() != UserRole.ADMIN && actor.role() != UserRole.SUPPORT) {
            throw new AccessDeniedException("You cannot assign this ticket.");
        }
        User assignee = findUserOrThrow(request.getSupportUserId());
        if (assignee.getRole() != UserRole.SUPPORT && assignee.getRole() != UserRole.EMPLOYEE) {
            throw new InvalidTicketAssignmentException("User with id " + assignee.getId() + " cannot be assigned to tickets.");
        }
        if (assignee.getStatus().name().equals("INACTIVE")) {
            throw new InvalidTicketAssignmentException("User with id " + assignee.getId() + " is inactive.");
        }
        if (ticket.getStatus() == TicketStatus.CLOSED || ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new InvalidTicketAssignmentException("Cannot assign a closed or cancelled ticket.");
        }
        ticket.setAssignedTo(assignee);
        if (ticket.getStatus() == TicketStatus.OPEN || ticket.getStatus() == TicketStatus.NEW) {
            ticket.setStatus(TicketStatus.ASSIGNED);
        }
        Ticket updatedTicket = ticketRepository.save(ticket);
        logger.info("TICKET_ASSIGNED ticketId={} actorId={} assigneeId={}", id, actor.id(), assignee.getId());
        return ticketMapper.toResponse(updatedTicket);
    }

    @Override
    @Transactional
    public void cancelTicket(Long id) {
        CurrentUser actor = currentUserProvider.get();
        if (actor.role() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only admins can cancel tickets.");
        }
        Ticket ticket =findTicketOrThrow(id);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new InvalidTicketStatusException("Cannot cancel a closed or already cancelled ticket.");
        }
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new InvalidTicketStatusException("Ticket is already cancelled.");
        }
        ticket.setStatus(TicketStatus.CANCELLED);
        ticketRepository.save(ticket);
        logger.info("TICKET_CANCELLED ticketId={} actorId={}", id, actor.id());
    }

    private List<Ticket> visibleTickets(CurrentUser actor) {
        return switch (actor.role()) {
            case ADMIN -> ticketRepository.findAll();
            case EMPLOYEE -> ticketRepository.findVisibleToEmployee(actor.id());
            case SUPPORT -> ticketRepository.findByAssignedToId(actor.id());
        };
    }

    private Ticket findAccessibleTicket(Long id, CurrentUser actor) {
        return switch (actor.role()) {
            case ADMIN -> findTicketOrThrow(id);
            case EMPLOYEE -> ticketRepository.findByIdVisibleToEmployee(id, actor.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket not found."));
            case SUPPORT -> ticketRepository.findByIdAndAssignedToId(id, actor.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket not found."));
        };
    }

}
