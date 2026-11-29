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
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.enums.CommentVisibility;
import com.elif0luna.supportticket.exception.InvalidCommentVisibilityException;
import com.elif0luna.supportticket.mapper.CommentMapper;


@Service 
public class CommentServiceImpl implements CommentService {
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    public CommentServiceImpl(TicketRepository ticketRepository, UserRepository userRepository,
            CommentRepository commentRepository, CommentMapper commentMapper) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.commentMapper = commentMapper;
    }

    private Ticket findTicketOrThrow(Long id){
        return ticketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
    }

    private User findUserOrThrow(Long id){
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }


    @Override
    public CommentResponse addComment(Long ticketId, CreateCommentRequest request) {
        Ticket ticket =findTicketOrThrow(ticketId);
        User user = findUserOrThrow(request.getUserId());
        if (user.getRole()== UserRole.EMPLOYEE && request.getCommentVisibility() == CommentVisibility.INTERNAL) {
            throw new InvalidCommentVisibilityException("Employees cannot add internal comments.");
        }
        Comment comment = commentMapper.toEntity(request, ticket, user);
        Comment savedComment = commentRepository.save(comment);
        return commentMapper.toResponse(savedComment); 
    }

    @Override
    public List<CommentResponse> getCommentsByTicketId(Long ticketId) {
        findTicketOrThrow(ticketId);
        return commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId).stream().map(commentMapper::toResponse).toList();
    }

    

    

}
