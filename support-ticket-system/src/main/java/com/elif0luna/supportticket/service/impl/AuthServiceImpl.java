package com.elif0luna.supportticket.service.impl;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.elif0luna.supportticket.dto.auth.AuthTokens;
import com.elif0luna.supportticket.dto.auth.LoginRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.enums.UserStatus;
import com.elif0luna.supportticket.exception.InvalidRefreshTokenException;
import com.elif0luna.supportticket.exception.RefreshTokenReuseException;
import com.elif0luna.supportticket.mapper.UserMapper;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.security.CurrentUser;
import com.elif0luna.supportticket.security.CurrentUserProvider;
import com.elif0luna.supportticket.security.CustomUserDetails;
import com.elif0luna.supportticket.security.JwtService;
import com.elif0luna.supportticket.service.AccountTokenService;
import com.elif0luna.supportticket.service.AuthService;
import com.elif0luna.supportticket.service.EmailDeliveryService;
import com.elif0luna.supportticket.session.TokenHash;
import com.elif0luna.supportticket.session.model.AccountToken;
import com.elif0luna.supportticket.session.model.AccountTokenPurpose;
import com.elif0luna.supportticket.session.model.RefreshToken;
import com.elif0luna.supportticket.session.model.UserSession;
import com.elif0luna.supportticket.session.repository.RefreshTokenRepository;
import com.elif0luna.supportticket.session.repository.UserSessionRepository;

@Service
public class AuthServiceImpl implements AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final Duration PASSWORD_RESET_LIFETIME = Duration.ofMinutes(15);
    private static final Duration EMAIL_VERIFICATION_LIFETIME = Duration.ofHours(24);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AccountTokenService accountTokenService;
    private final EmailDeliveryService emailDeliveryService;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final CurrentUserProvider currentUserProvider;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserRepository userRepository,
            UserSessionRepository userSessionRepository,
            RefreshTokenRepository refreshTokenRepository,
            AccountTokenService accountTokenService,
            EmailDeliveryService emailDeliveryService,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            CurrentUserProvider currentUserProvider) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.accountTokenService = accountTokenService;
        this.emailDeliveryService = emailDeliveryService;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    @Transactional
    public AuthTokens login(LoginRequest request, String userAgent, String ipAddress) {
        String email = normalizeEmail(request.getEmail());
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword()));
        } catch (AuthenticationException exception) {
            logger.warn("AUTH_LOGIN_FAILURE accountFingerprint={} sourceFingerprint={}",
                    TokenHash.sha256(email), fingerprint(ipAddress));
            throw exception;
        }

        CustomUserDetails details = (CustomUserDetails) authentication.getPrincipal();
        User user = userRepository.findById(details.getId())
                .orElseThrow(() -> new AuthenticationServiceException("Authenticated account is unavailable."));
        Instant now = Instant.now();
        Instant refreshExpiry = now.plusSeconds(jwtService.getRefreshTokenTtlSeconds());
        UserSession session = new UserSession();
        session.setUser(user);
        session.setDeviceInfo(sanitize(userAgent, 512));
        session.setUserAgent(sanitize(userAgent, 128));
        session.setIpAddress(sanitize(ipAddress, 45));
        session.setCreatedAt(now);
        session.setLastUsedAt(now);
        session.setExpiresAt(refreshExpiry);
        UserSession savedSession = userSessionRepository.save(session);
        String rawRefreshToken = newRefreshToken();
        saveRefreshToken(savedSession, rawRefreshToken, refreshExpiry);
        logger.info("AUTH_SESSION_CREATED userId={} sessionId={}", user.getId(), savedSession.getId());
        return new AuthTokens(
                jwtService.generateAccessToken(details.getId(),
                        authentication.getAuthorities().stream().map(a -> a.getAuthority()).toList(),
                        savedSession.getId()),
                rawRefreshToken,
                jwtService.getAccessTokenTtlSeconds());
    }

    @Override
    @Transactional(noRollbackFor = {InvalidRefreshTokenException.class, RefreshTokenReuseException.class})
    public AuthTokens refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        RefreshToken current = refreshTokenRepository.findByTokenHashForUpdate(TokenHash.sha256(rawRefreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        UserSession session = current.getSession();
        Instant now = Instant.now();
        if (current.getUsedAt() != null) {
            revokeSession(session, now);
            logger.error("AUTH_REFRESH_REUSE_DETECTED userId={} sessionId={}",
                    session.getUser().getId(), session.getId());
            throw new RefreshTokenReuseException();
        }
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now)
                || session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)
                || session.getUser().getStatus() != UserStatus.ACTIVE
                || !session.getUser().isEmailVerified()) {
            revokeSession(session, now);
            throw new InvalidRefreshTokenException();
        }

        current.setUsedAt(now);
        refreshTokenRepository.save(current);
        String nextRefreshToken = newRefreshToken();
        Instant nextExpiry = now.plusSeconds(jwtService.getRefreshTokenTtlSeconds());
        saveRefreshToken(session, nextRefreshToken, nextExpiry);
        session.setLastUsedAt(now);
        session.setExpiresAt(nextExpiry);
        userSessionRepository.save(session);
        return new AuthTokens(
                jwtService.generateAccessToken(session.getUser().getId(),
                        java.util.List.of("ROLE_" + session.getUser().getRole().name()),
                        session.getId()),
                nextRefreshToken,
                jwtService.getAccessTokenTtlSeconds());
    }

    @Override
    @Transactional
    public void logoutCurrentSession() {
        CurrentUser current = currentUserProvider.get();
        UserSession session = userSessionRepository.findByIdForUpdate(current.sessionId()).orElse(null);
        if (session != null) {
            revokeSession(session, Instant.now());
            logger.info("AUTH_SESSION_REVOKED userId={} sessionId={} reason=logout", current.id(), session.getId());
        }
    }

    @Override
    @Transactional
    public void logoutAllSessions() {
        CurrentUser current = currentUserProvider.get();
        int revoked = userSessionRepository.revokeAllForUser(current.id(), Instant.now());
        logger.info("AUTH_SESSIONS_REVOKED userId={} count={} reason=logout_all", current.id(), revoked);
    }

    @Override
    @Transactional
    public void requestPasswordReset(String emailAddress) {
        userRepository.findByEmailIgnoreCase(normalizeEmail(emailAddress))
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .ifPresent(user -> {
                    String token = accountTokenService.issue(user, AccountTokenPurpose.PASSWORD_RESET, PASSWORD_RESET_LIFETIME);
                    emailDeliveryService.sendPasswordReset(user, token);
                });
    }

    @Override
    @Transactional
    public void completePasswordReset(String rawToken, String newPassword) {
        AccountToken token = accountTokenService.consume(rawToken, AccountTokenPurpose.PASSWORD_RESET);
        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        userSessionRepository.revokeAllForUser(user.getId(), Instant.now());
        logger.info("AUTH_PASSWORD_RESET userId={}", user.getId());
    }

    @Override
    @Transactional
    public void requestEmailVerification(String emailAddress) {
        userRepository.findByEmailIgnoreCase(normalizeEmail(emailAddress))
                .filter(user -> user.getStatus() == UserStatus.ACTIVE && !user.isEmailVerified())
                .ifPresent(user -> {
                    String token = accountTokenService.issue(user, AccountTokenPurpose.EMAIL_VERIFICATION, EMAIL_VERIFICATION_LIFETIME);
                    emailDeliveryService.sendEmailVerification(user, token);
                });
    }

    @Override
    @Transactional
    public void verifyEmail(String rawToken) {
        AccountToken token = accountTokenService.consume(rawToken, AccountTokenPurpose.EMAIL_VERIFICATION);
        User user = token.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
        logger.info("AUTH_EMAIL_VERIFIED userId={}", user.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse currentUser() {
        CurrentUser current = currentUserProvider.get();
        User user = userRepository.findById(current.id())
                .orElseThrow(() -> new AuthenticationServiceException("Authenticated account is unavailable."));
        return userMapper.toResponse(user);
    }

    private void saveRefreshToken(UserSession session, String value, Instant expiresAt) {
        RefreshToken token = new RefreshToken();
        token.setSession(session);
        token.setTokenHash(TokenHash.sha256(value));
        token.setExpiresAt(expiresAt);
        refreshTokenRepository.save(token);
    }

    private String newRefreshToken() {
        byte[] random = new byte[48];
        secureRandom.nextBytes(random);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    private void revokeSession(UserSession session, Instant now) {
        session.setRevokedAt(now);
        userSessionRepository.save(session);
        refreshTokenRepository.revokeAllForSession(session.getId(), now);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String fingerprint(String value) {
        return TokenHash.sha256(value == null ? "" : value);
    }

    private String sanitize(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String normalized = value.replaceAll("[\\p{Cntrl}]", "").trim();
        return normalized.length() > maxLength ? normalized.substring(0, maxLength) : normalized;
    }
}
