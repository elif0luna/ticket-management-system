package com.elif0luna.supportticket.service;

import com.elif0luna.supportticket.dto.comments.CreateCommentRequest;
import com.elif0luna.supportticket.dto.comments.CommentResponse;
import java.util.List;

public interface CommentService {
    CommentResponse addComment(Long ticketId, CreateCommentRequest request);
    List<CommentResponse> getCommentsByTicketId(Long ticketId);
}
