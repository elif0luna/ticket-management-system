package com.elif0luna.supportticket.service.impl;

import java.util.List;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import com.elif0luna.supportticket.enums.UserRole;
import com.elif0luna.supportticket.enums.UserStatus;
import com.elif0luna.supportticket.service.AccountTokenService;
import com.elif0luna.supportticket.service.EmailDeliveryService;
import com.elif0luna.supportticket.session.model.AccountTokenPurpose;
import com.elif0luna.supportticket.session.repository.UserSessionRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.elif0luna.supportticket.dto.user.CreateUserRequest;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.model.User;
import com.elif0luna.supportticket.dto.user.UpdateUserRequest;
import com.elif0luna.supportticket.dto.user.UpdateUserStatusRequest;
import com.elif0luna.supportticket.dto.user.ReviewUserRoleRequest;
import com.elif0luna.supportticket.dto.auth.RegisterRequest;
import com.elif0luna.supportticket.service.UserService;
import com.elif0luna.supportticket.repository.UserRepository;
import com.elif0luna.supportticket.mapper.UserMapper;
import com.elif0luna.supportticket.exception.ResourceNotFoundException;
import com.elif0luna.supportticket.exception.UserAlreadyExistsException;
import com.elif0luna.supportticket.session.TokenHash;

@Service
public class UserServiceImpl implements UserService{
    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);
    private static final Duration EMAIL_VERIFICATION_LIFETIME = Duration.ofHours(24);
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AccountTokenService accountTokenService;
    private final EmailDeliveryService emailDeliveryService;
    private final UserSessionRepository userSessionRepository;
    public UserServiceImpl(
            UserRepository userRepository,
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            AccountTokenService accountTokenService,
            EmailDeliveryService emailDeliveryService,
            UserSessionRepository userSessionRepository) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.accountTokenService = accountTokenService;
        this.emailDeliveryService = emailDeliveryService;
        this.userSessionRepository = userSessionRepository;
    }

    private User findUserOrThrow(Long id){
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
    
    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if(userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
			throw new UserAlreadyExistsException("User is already exist with this email "+request.getEmail());
		}
        request.setEmail(normalizedEmail);
		User user = userMapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
		User savedUser = userRepository.save(user);
        logger.info("USER_CREATED userId={} role={} status={}",
                savedUser.getId(), savedUser.getRole(), savedUser.getStatus());
		return userMapper.toResponse(savedUser);
    }

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        if (request.getRole() != UserRole.EMPLOYEE && request.getRole() != UserRole.SUPPORT) {
            throw new IllegalArgumentException("Choose Employee or Support. Administrator accounts can only be assigned by an admin.");
        }

        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new UserAlreadyExistsException("An account already exists with this email.");
        }

        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(normalizedEmail);
        user.setDepartment(request.getDepartment().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRole.EMPLOYEE);
        user.setRequestedRole(request.getRole() == UserRole.SUPPORT ? UserRole.SUPPORT : null);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);

        User savedUser = userRepository.save(user);
        logger.info("AUTH_REGISTRATION_CREATED userId={} requestedRole={} status=ACTIVE emailFingerprint={}",
                savedUser.getId(),
                savedUser.getRequestedRole() == null ? "EMPLOYEE" : savedUser.getRequestedRole(),
                TokenHash.sha256(normalizedEmail));
    }
    
    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
			.stream()
			.map(user -> userMapper.toResponse(user))
			.toList();
    }
    @Override
    public UserResponse getUserById(Long id) {
        User user = findUserOrThrow(id);
		return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = findUserOrThrow(id);
        UserRole previousRole = user.getRole();
        String previousEmail = user.getEmail();
        String normalizedEmail = normalizeEmail(request.getEmail());
        userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new UserAlreadyExistsException("A user already exists with this email."); });
        request.setEmail(normalizedEmail);
		userMapper.toEntity(user, request);
		User updatedUser = userRepository.save(user);
        if (previousRole != updatedUser.getRole() || !previousEmail.equalsIgnoreCase(normalizedEmail)) {
            userSessionRepository.revokeAllForUser(id, Instant.now());
        }
        if (previousRole != updatedUser.getRole()) {
            logger.warn("USER_ROLE_CHANGED userId={} oldRole={} newRole={}", id, previousRole, updatedUser.getRole());
        }
		return userMapper.toResponse(updatedUser);
    }
    @Override 
    @Transactional
    public UserResponse updateUserStatus(Long id, UpdateUserStatusRequest request) {
        User user = findUserOrThrow(id);
        UserStatus previousStatus = user.getStatus();
		userMapper.toEntity(user, request);
		User updatedUser = userRepository.save(user);
        if (previousStatus != updatedUser.getStatus()) {
            userSessionRepository.revokeAllForUser(id, Instant.now());
            logger.warn("USER_STATUS_CHANGED userId={} oldStatus={} newStatus={}", id, previousStatus, updatedUser.getStatus());
        }
		return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional
    public UserResponse reviewRoleRequest(Long id, ReviewUserRoleRequest request) {
        User user = findUserOrThrow(id);
        UserRole requestedRole = user.getRequestedRole();
        if (requestedRole != UserRole.SUPPORT) {
            throw new IllegalArgumentException("This user has no pending Support role request.");
        }

        if (Boolean.TRUE.equals(request.getApproved())) {
            if (user.getStatus() != UserStatus.ACTIVE) {
                throw new IllegalArgumentException("Activate the user's account before approving the Support role.");
            }
            user.setRole(UserRole.SUPPORT);
            userSessionRepository.revokeAllForUser(id, Instant.now());
            logger.warn("USER_ROLE_REQUEST_APPROVED userId={} requestedRole={}", id, requestedRole);
        } else {
            logger.info("USER_ROLE_REQUEST_DENIED userId={} requestedRole={}", id, requestedRole);
        }
        user.setRequestedRole(null);
        User updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}