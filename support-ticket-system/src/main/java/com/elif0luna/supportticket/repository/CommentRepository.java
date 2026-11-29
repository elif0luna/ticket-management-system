package com.elif0luna.supportticket.repository;

import com.elif0luna.supportticket.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import com.elif0luna.supportticket.enums.CommentVisibility;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
    List<Comment> findByTicketIdAndCommentvisibilityOrderByCreatedAtAsc(Long ticketId, CommentVisibility visibility);
}
