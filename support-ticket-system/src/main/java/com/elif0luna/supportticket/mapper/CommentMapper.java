package com.elif0luna.supportticket.mapper;

import org.springframework.stereotype.Component;

import com.elif0luna.supportticket.dto.comments.CommentResponse;
import com.elif0luna.supportticket.dto.comments.CreateCommentRequest;
import com.elif0luna.supportticket.model.Comment;
import com.elif0luna.supportticket.model.Ticket;
import com.elif0luna.supportticket.model.User;

@Component
public class CommentMapper {
    public CommentResponse toResponse(Comment savedComment) {
        CommentResponse response = new CommentResponse();
        response.setId(savedComment.getId());
        response.setTicketId(savedComment.getTicket().getId());
        response.setUserId(savedComment.getCommentedBy().getId());
        response.setUserName(savedComment.getCommentedBy().getFirstName()+ " " + savedComment.getCommentedBy().getLastName());
        response.setMessage(savedComment.getMessage());
        response.setCommentVisibility(savedComment.getCommentvisibility());
        response.setCreatedAt(savedComment.getCreatedAt());
        return response;
    }

    public Comment toEntity(CreateCommentRequest request, Ticket ticket, User user) {
        Comment comment = new Comment();
        comment.setTicket(ticket);
        comment.setCommentedBy(user);
        comment.setMessage(request.getMessage().trim());
        comment.setCommentvisibility(request.getCommentVisibility());
        return comment;
    }
}
