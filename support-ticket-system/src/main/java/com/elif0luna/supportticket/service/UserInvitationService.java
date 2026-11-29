package com.elif0luna.supportticket.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.elif0luna.supportticket.dto.auth.AcceptInvitationRequest;
import com.elif0luna.supportticket.dto.auth.InvitationDetails;
import com.elif0luna.supportticket.dto.user.CreateUserInvitationRequest;
import com.elif0luna.supportticket.enums.UserStatus;
import com.elif0luna.supportticket.exception.InvalidAccountTokenException;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import com.elif0luna.supportticket.exception.UserAlreadyExistsException;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.security.CurrentUserProvider;
import com.elif0luna.supportticket.session.TokenHash;
import com.elif0luna.supportticket.session.model.AccountTokenPurpose;
import com.elif0luna.supportticket.session.model.UserInvitation;
import com.elif0luna.supportticket.session.repository.UserInvitationRepository;

@Service
public class UserInvitationService {
    private static final Logger logger = LoggerFactory.getLogger(UserInvitationService.class);
    private static final Duration INVITATION_LIFETIME = Duration.ofHours(48);
    private static final Duration EMAIL_VERIFICATION_LIFETIME = Duration.ofHours(24);

    private final UserInvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;
    private final PasswordEncoder passwordEncoder;
    private final AccountTokenService accountTokenService;
    private final EmailDeliveryService emailDeliveryService;
    private final SecureRandom secureRandom = new SecureRandom();

    public UserInvitationService(
            UserInvitationRepository invitationRepository,
            UserRepository userRepository,
            CurrentUserProvider currentUserProvider,
            PasswordEncoder passwordEncoder,
            AccountTokenService accountTokenService,
            EmailDeliveryService emailDeliveryService) {
        this.invitationRepository = invitationRepository;
        this.userRepository = userRepository;
        this.currentUserProvider = currentUserProvider;
        this.passwordEncoder = passwordEncoder;
        this.accountTokenService = accountTokenService;
        this.emailDeliveryService = emailDeliveryService;
    }

    @Transactional
    public void createInvitation(CreateUserInvitationRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new UserAlreadyExistsException("A user already exists with this email.");
        }

        User inviter = userRepository.findById(currentUserProvider.get().id())
                .orElseThrow(() -> new ResourceNotFoundException("Inviting administrator was not found."));
        Instant now = Instant.now();
        invitationRepository.revokePendingForEmail(email, now);

        String rawToken = newInvitationToken();
        UserInvitation invitation = new UserInvitation();
        invitation.setFirstName(request.getFirstName().trim());
        invitation.setLastName(request.getLastName().trim());
        invitation.setEmail(email);
        invitation.setDepartment(request.getDepartment().trim());
        invitation.setRole(request.getRole());
        invitation.setTokenHash(TokenHash.sha256(rawToken));
        invitation.setCreatedAt(now);
        invitation.setExpiresAt(now.plus(INVITATION_LIFETIME));
        invitation.setInvitedBy(inviter);
        invitationRepository.save(invitation);

        emailDeliveryService.sendUserInvitation(email, request.getFirstName().trim(), rawToken);
        logger.info("AUTH_INVITATION_CREATED invitedBy={} role={} emailFingerprint={}",
                inviter.getId(), invitation.getRole(), TokenHash.sha256(email));
    }

    @Transactional(readOnly = true)
    public InvitationDetails inspectInvitation(String rawToken) {
        UserInvitation invitation = invitationRepository.findByTokenHash(TokenHash.sha256(requireToken(rawToken)))
                .orElseThrow(InvalidAccountTokenException::new);
        ensureUsable(invitation);
        return details(invitation);
    }

    @Transactional
    public void acceptInvitation(AcceptInvitationRequest request) {
        String rawToken = requireToken(request.getToken());
        UserInvitation invitation = invitationRepository.findByTokenHashForUpdate(TokenHash.sha256(rawToken))
                .orElseThrow(InvalidAccountTokenException::new);
        ensureUsable(invitation);

        if (userRepository.findByEmailIgnoreCase(invitation.getEmail()).isPresent()) {
            invitation.setRevokedAt(Instant.now());
            invitationRepository.save(invitation);
            throw new UserAlreadyExistsException("This invitation can no longer be used. Contact your administrator.");
        }

        User user = new User();
        user.setFirstName(invitation.getFirstName());
        user.setLastName(invitation.getLastName());
        user.setEmail(invitation.getEmail());
        user.setDepartment(invitation.getDepartment());
        user.setRole(invitation.getRole());
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(false);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        User savedUser = userRepository.save(user);

        invitation.setConsumedAt(Instant.now());
        invitationRepository.save(invitation);

        String verificationToken = accountTokenService.issue(
                savedUser,
                AccountTokenPurpose.EMAIL_VERIFICATION,
                EMAIL_VERIFICATION_LIFETIME);
        emailDeliveryService.sendEmailVerification(savedUser, verificationToken);
        logger.info("AUTH_INVITATION_ACCEPTED userId={} role={}", savedUser.getId(), savedUser.getRole());
    }

    private InvitationDetails details(UserInvitation invitation) {
        return new InvitationDetails(
                invitation.getFirstName(),
                invitation.getLastName(),
                invitation.getEmail(),
                invitation.getDepartment(),
                invitation.getRole(),
                invitation.getExpiresAt());
    }

    private void ensureUsable(UserInvitation invitation) {
        Instant now = Instant.now();
        if (invitation.getConsumedAt() != null
                || invitation.getRevokedAt() != null
                || !invitation.getExpiresAt().isAfter(now)) {
            throw new InvalidAccountTokenException();
        }
    }

    private String requireToken(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidAccountTokenException();
        }
        return token;
    }

    private String newInvitationToken() {
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
