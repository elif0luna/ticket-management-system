package com.elif0luna.supportticket.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import com.elif0luna.supportticket.dto.comments.CreateCommentRequest;
import com.elif0luna.supportticket.util.ResponseUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;

import com.elif0luna.supportticket.dto.comments.CommentResponse;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.service.CommentService;
import org.springframework.web.bind.annotation.GetMapping;

@RestController 
@RequestMapping ("/tickets/{ticketId}/comments")
public class CommentController {

    private final CommentService commentService;
    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }
    @Secured({"ROLE_ADMIN", "ROLE_EMPLOYEE", "ROLE_SUPPORT"})
    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> addComment(@PathVariable Long ticketId, @Valid @RequestBody CreateCommentRequest request) {
        CommentResponse commentResponse = commentService.addComment(ticketId, request);
        
        return ResponseUtils.getResponse(HttpStatus.CREATED, "Comment added successfully", commentResponse);
    }
    @Secured({"ROLE_ADMIN", "ROLE_EMPLOYEE", "ROLE_SUPPORT"})
    @GetMapping
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getCommentsByTicketId(@PathVariable Long ticketId) {
        List<CommentResponse> response = commentService.getCommentsByTicketId(ticketId);
        return ResponseUtils.getResponse(HttpStatus.OK, "Comments retrieved successfully", response);
    }
    
    
}
