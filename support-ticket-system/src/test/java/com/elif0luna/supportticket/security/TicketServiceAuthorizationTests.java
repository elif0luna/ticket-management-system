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

import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import com.elif0luna.supportticket.mapper.TicketMapper;
import com.elif0luna.supportticket.repository.CategoryRepository;
import com.elif0luna.supportticket.repository.TicketRepository;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.service.impl.TicketServiceImpl;

@ExtendWith(MockitoExtension.class)
class TicketServiceAuthorizationTests {
    @Mock private TicketRepository tickets;
    @Mock private UserRepository users;
    @Mock private CategoryRepository categories;
    @Mock private TicketMapper mapper;
    @Mock private CurrentUserProvider currentUserProvider;

    private TicketServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TicketServiceImpl(tickets, users, categories, mapper, currentUserProvider);
    }

    @Test
    void employeeCannotReadAnotherUsersTicket() {
        when(currentUserProvider.get()).thenReturn(new CurrentUser(41L, UserRole.EMPLOYEE, UUID.randomUUID()));
        when(tickets.findByIdVisibleToEmployee(99L, 41L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getTicketById(99L));

        verify(tickets).findByIdVisibleToEmployee(99L, 41L);
        verify(tickets, never()).findById(99L);
    }
}
