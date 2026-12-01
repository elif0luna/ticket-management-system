package com.elif0luna.supportticket.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.elif0luna.supportticket.dto.auth.RegisterRequest;
import com.elif0luna.supportticket.dto.user.ReviewUserRoleRequest;
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.enums.UserStatus;
import com.elif0luna.supportticket.mapper.UserMapper;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.service.AccountTokenService;
import com.elif0luna.supportticket.service.EmailDeliveryService;
import com.elif0luna.supportticket.session.repository.UserSessionRepository;

@ExtendWith(MockitoExtension.class)
class UserRegistrationTests {
    @Mock private UserRepository users;
    @Mock private UserMapper mapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AccountTokenService accountTokenService;
    @Mock private EmailDeliveryService emailDeliveryService;
    @Mock private UserSessionRepository userSessionRepository;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(
                users, mapper, passwordEncoder, accountTokenService, emailDeliveryService, userSessionRepository);
    }

    @Test
    void registrationGrantsEmployeeAndKeepsSupportAsPendingRequest() {
        when(users.findByEmailIgnoreCase("person@example.org")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("a-strong-password")).thenReturn("bcrypt-hash");
        when(users.save(any(User.class))).thenAnswer(call -> {
            User saved = call.getArgument(0);
            saved.setId(12L);
            return saved;
        });

        RegisterRequest request = new RegisterRequest();
        request.setFirstName(" Taylor ");
        request.setLastName(" Rivers ");
        request.setEmail(" Person@Example.org ");
        request.setDepartment(" Customer Care ");
        request.setPassword("a-strong-password");
        request.setRole(UserRole.SUPPORT);

        service.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).save(userCaptor.capture());
        User created = userCaptor.getValue();
        assertEquals("Taylor", created.getFirstName());
        assertEquals("Rivers", created.getLastName());
        assertEquals("person@example.org", created.getEmail());
        assertEquals("Customer Care", created.getDepartment());
        assertEquals(UserRole.EMPLOYEE, created.getRole());
        assertEquals(UserRole.SUPPORT, created.getRequestedRole());
        assertEquals(UserStatus.ACTIVE, created.getStatus());
        assertEquals(true, created.isEmailVerified());
        assertEquals("bcrypt-hash", created.getPassword());
        verifyNoInteractions(emailDeliveryService, accountTokenService);
    }

    @Test
    void registrationRejectsAdministratorRoleEvenIfClientSubmitsIt() {
        RegisterRequest request = new RegisterRequest();
        request.setRole(UserRole.ADMIN);

        assertThrows(IllegalArgumentException.class, () -> service.register(request));

        verify(users, never()).save(any(User.class));
    }

    @Test
    void administratorCanApproveSupportRequestOnlyAfterEmailVerification() {
        User pending = pendingSupportUser(true);
        when(users.findById(12L)).thenReturn(Optional.of(pending));
        when(users.save(pending)).thenReturn(pending);
        ReviewUserRoleRequest review = new ReviewUserRoleRequest();
        review.setApproved(true);

        service.reviewRoleRequest(12L, review);

        assertEquals(UserRole.SUPPORT, pending.getRole());
        assertNull(pending.getRequestedRole());
        verify(userSessionRepository).revokeAllForUser(eq(12L), any());
    }

    @Test
    void inactiveAccountCannotReceiveSupportRoleApproval() {
        User pending = pendingSupportUser(false);
        pending.setStatus(UserStatus.INACTIVE);
        when(users.findById(12L)).thenReturn(Optional.of(pending));
        ReviewUserRoleRequest review = new ReviewUserRoleRequest();
        review.setApproved(true);

        assertThrows(IllegalArgumentException.class, () -> service.reviewRoleRequest(12L, review));

        assertEquals(UserRole.EMPLOYEE, pending.getRole());
        assertEquals(UserRole.SUPPORT, pending.getRequestedRole());
        verify(users, never()).save(pending);
    }

    private User pendingSupportUser(boolean verified) {
        User user = new User();
        user.setId(12L);
        user.setRole(UserRole.EMPLOYEE);
        user.setRequestedRole(UserRole.SUPPORT);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(verified);
        return user;
    }
}
