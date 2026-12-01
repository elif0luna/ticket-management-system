package com.elif0luna.supportticket.security;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.elif0luna.supportticket.dto.comments.CreateCommentRequest;
import com.elif0luna.supportticket.enums.CommentVisibility;
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.exception.InvalidCommentVisibilityException;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import com.elif0luna.supportticket.mapper.CommentMapper;
import com.elif0luna.supportticket.model.Ticket;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.repository.CommentRepository;
import com.elif0luna.supportticket.repository.TicketRepository;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.service.impl.CommentServiceImpl;

@ExtendWith(MockitoExtension.class)
class CommentServiceAuthorizationTests {
    @Mock private TicketRepository tickets;
    @Mock private UserRepository users;
    @Mock private CommentRepository comments;
    @Mock private CommentMapper mapper;
    @Mock private CurrentUserProvider currentUserProvider;

    private CommentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CommentServiceImpl(tickets, users, comments, mapper, currentUserProvider);
    }

    @Test
    void employeeCannotReadAnotherUsersTicketComments() {
        when(currentUserProvider.get()).thenReturn(new CurrentUser(41L, UserRole.EMPLOYEE, UUID.randomUUID()));
        when(tickets.findByIdVisibleToEmployee(99L, 41L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getCommentsByTicketId(99L));

        verify(comments, never()).findByTicketIdOrderByCreatedAtAsc(99L);
    }

    @Test
    void employeeCannotAddAnInternalComment() {
        CurrentUser employee = new CurrentUser(41L, UserRole.EMPLOYEE, UUID.randomUUID());
        User user = new User();
        user.setRole(UserRole.EMPLOYEE);
        CreateCommentRequest request = new CreateCommentRequest();
        request.setMessage("Private staff note");
        request.setCommentVisibility(CommentVisibility.INTERNAL);

        when(currentUserProvider.get()).thenReturn(employee);
        when(tickets.findByIdVisibleToEmployee(7L, 41L)).thenReturn(Optional.of(new Ticket()));
        when(users.findById(41L)).thenReturn(Optional.of(user));

        assertThrows(InvalidCommentVisibilityException.class, () -> service.addComment(7L, request));

        verify(comments, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
