package com.elif0luna.supportticket.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import com.elif0luna.supportticket.dto.comments.CreateCommentRequest;
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import com.elif0luna.supportticket.model.Comment;
import com.elif0luna.supportticket.model.Ticket;
import com.elif0luna.supportticket.repository.TicketRepository;
import com.elif0luna.supportticket.dto.comments.CommentResponse;
import com.elif0luna.supportticket.service.CommentService;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.repository.CommentRepository;
import com.elif0luna.supportticket.enums.CommentVisibility;
import com.elif0luna.supportticket.exception.InvalidCommentVisibilityException;
import com.elif0luna.supportticket.mapper.CommentMapper;
import com.elif0luna.supportticket.security.CurrentUser;
import com.elif0luna.supportticket.security.CurrentUserProvider;
import org.springframework.security.access.AccessDeniedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;


@Service 
@Transactional(readOnly = true)
public class CommentServiceImpl implements CommentService {
    private static final Logger logger = LoggerFactory.getLogger(CommentServiceImpl.class);
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final CurrentUserProvider currentUserProvider;
    public CommentServiceImpl(TicketRepository ticketRepository, UserRepository userRepository,
            CommentRepository commentRepository, CommentMapper commentMapper, CurrentUserProvider currentUserProvider) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.commentMapper = commentMapper;
        this.currentUserProvider = currentUserProvider;
    }

    private Ticket findTicketOrThrow(Long id){
        return ticketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
    }

    private User findUserOrThrow(Long id){
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }


    @Override
    @Transactional
    public CommentResponse addComment(Long ticketId, CreateCommentRequest request) {
        CurrentUser actor = currentUserProvider.get();
        Ticket ticket = findAccessibleTicket(ticketId, actor);
        User user = findUserOrThrow(actor.id());
        if (actor.role() == UserRole.EMPLOYEE && request.getCommentVisibility() == CommentVisibility.INTERNAL) {
            throw new InvalidCommentVisibilityException("Employees cannot add internal comments.");
        }
        if (actor.role() != UserRole.ADMIN && actor.role() != UserRole.SUPPORT && actor.role() != UserRole.EMPLOYEE) {
            throw new AccessDeniedException("You cannot comment on this ticket.");
        }
        Comment comment = commentMapper.toEntity(request, ticket, user);
        Comment savedComment = commentRepository.save(comment);
        logger.info("TICKET_COMMENT_ADDED ticketId={} commentId={} actorId={} visibility={}",
                ticketId, savedComment.getId(), actor.id(), request.getCommentVisibility());
        return commentMapper.toResponse(savedComment); 
    }

    @Override
    public List<CommentResponse> getCommentsByTicketId(Long ticketId) {
        CurrentUser actor = currentUserProvider.get();
        findAccessibleTicket(ticketId, actor);
        List<Comment> comments = actor.role() == UserRole.EMPLOYEE
                ? commentRepository.findByTicketIdAndCommentvisibilityOrderByCreatedAtAsc(ticketId, CommentVisibility.PUBLIC)
                : commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
        return comments.stream().map(commentMapper::toResponse).toList();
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
