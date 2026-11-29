package com.elif0luna.supportticket.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.elif0luna.supportticket.dto.auth.AcceptInvitationRequest;
import com.elif0luna.supportticket.dto.user.CreateUserInvitationRequest;
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.enums.UserStatus;
import com.elif0luna.supportticket.exception.InvalidAccountTokenException;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.security.CurrentUser;
import com.elif0luna.supportticket.security.CurrentUserProvider;
import com.elif0luna.supportticket.service.AccountTokenService;
import com.elif0luna.supportticket.service.EmailDeliveryService;
import com.elif0luna.supportticket.service.UserInvitationService;
import com.elif0luna.supportticket.session.model.AccountTokenPurpose;
import com.elif0luna.supportticket.session.model.UserInvitation;
import com.elif0luna.supportticket.session.repository.UserInvitationRepository;

@ExtendWith(MockitoExtension.class)
class UserInvitationServiceTests {
    @Mock private UserInvitationRepository invitations;
    @Mock private UserRepository users;
    @Mock private CurrentUserProvider currentUserProvider;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AccountTokenService accountTokenService;
    @Mock private EmailDeliveryService emailDeliveryService;

    private UserInvitationService service;

    @BeforeEach
    void setUp() {
        service = new UserInvitationService(
                invitations,
                users,
                currentUserProvider,
                passwordEncoder,
                accountTokenService,
                emailDeliveryService);
    }

    @Test
    void invitationCreationStoresOnlyTokenHashAndSendsRawTokenByEmail() {
        User admin = new User();
        admin.setId(8L);
        when(currentUserProvider.get()).thenReturn(new CurrentUser(8L, UserRole.ADMIN, UUID.randomUUID()));
        when(users.findById(8L)).thenReturn(Optional.of(admin));
        when(users.findByEmailIgnoreCase("person@example.org")).thenReturn(Optional.empty());

        CreateUserInvitationRequest request = new CreateUserInvitationRequest();
        request.setFirstName("Taylor");
        request.setLastName("Rivers");
        request.setEmail(" Person@Example.org ");
        request.setDepartment("Customer Care");
        request.setRole(UserRole.EMPLOYEE);

        service.createInvitation(request);

        ArgumentCaptor<UserInvitation> invitationCaptor = ArgumentCaptor.forClass(UserInvitation.class);
        ArgumentCaptor<String> rawTokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(invitations).save(invitationCaptor.capture());
        UserInvitation invitation = invitationCaptor.getValue();
        assertEquals("person@example.org", invitation.getEmail());
        assertEquals(UserRole.EMPLOYEE, invitation.getRole());
        assertNotNull(invitation.getTokenHash());
        assertEquals(64, invitation.getTokenHash().length());
        verify(emailDeliveryService).sendUserInvitation(
                eq("person@example.org"),
                eq("Taylor"),
                rawTokenCaptor.capture());
        assertEquals(TokenHash.sha256(rawTokenCaptor.getValue()), invitation.getTokenHash());
        verify(users, never()).save(any(User.class));
    }

    @Test
    void acceptingInvitationCreatesActiveUnverifiedAccountWithAdministratorAssignedRole() {
        UserInvitation invitation = usableInvitation();
        when(invitations.findByTokenHashForUpdate(TokenHash.sha256("invite-token")))
                .thenReturn(Optional.of(invitation));
        when(users.findByEmailIgnoreCase("taylor@example.org")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("a-long-password")).thenReturn("encoded-password");
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(accountTokenService.issue(any(User.class), eq(AccountTokenPurpose.EMAIL_VERIFICATION), any()))
                .thenReturn("verification-token");

        AcceptInvitationRequest request = new AcceptInvitationRequest();
        request.setToken("invite-token");
        request.setPassword("a-long-password");

        service.acceptInvitation(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).save(userCaptor.capture());
        User created = userCaptor.getValue();
        assertEquals("Taylor", created.getFirstName());
        assertEquals("taylor@example.org", created.getEmail());
        assertEquals(UserRole.SUPPORT, created.getRole());
        assertEquals(UserStatus.ACTIVE, created.getStatus());
        assertFalse(created.isEmailVerified());
        assertEquals("encoded-password", created.getPassword());
        assertNotNull(invitation.getConsumedAt());
        verify(emailDeliveryService).sendEmailVerification(created, "verification-token");

        assertThrows(InvalidAccountTokenException.class, () -> service.acceptInvitation(request));
        verify(users).save(created);
    }

    @Test
    void expiredInvitationCannotBeInspectedOrAccepted() {
        UserInvitation invitation = usableInvitation();
        invitation.setExpiresAt(Instant.now().minusSeconds(1));
        when(invitations.findByTokenHash(TokenHash.sha256("invite-token")))
                .thenReturn(Optional.of(invitation));

        assertThrows(InvalidAccountTokenException.class, () -> service.inspectInvitation("invite-token"));

        verify(users, never()).save(any(User.class));
        assertNull(invitation.getConsumedAt());
    }

    private UserInvitation usableInvitation() {
        UserInvitation invitation = new UserInvitation();
        invitation.setFirstName("Taylor");
        invitation.setLastName("Rivers");
        invitation.setEmail("taylor@example.org");
        invitation.setDepartment("Customer Care");
        invitation.setRole(UserRole.SUPPORT);
        invitation.setTokenHash(TokenHash.sha256("invite-token"));
        invitation.setCreatedAt(Instant.now());
        invitation.setExpiresAt(Instant.now().plusSeconds(3600));
        return invitation;
    }
}
