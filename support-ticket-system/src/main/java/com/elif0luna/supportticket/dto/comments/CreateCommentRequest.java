package com.elif0luna.supportticket.dto.comments;

import com.elif0luna.supportticket.enums.CommentVisibility;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateCommentRequest {

    @NotNull(message="userId is required")
    private Long userId;

    @NotBlank(message="comment message is required")
    @Size(max=2000, message="comment message must be less than or equal to 2000 characters")
    private String message;

    @NotNull(message="comment visibility is required")
    private CommentVisibility commentVisibility;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public CommentVisibility getCommentVisibility() {
        return commentVisibility;
    }

    public void setCommentVisibility(CommentVisibility commentVisibility) {
        this.commentVisibility = commentVisibility;
    }
}
