package com.elif0luna.supportticket.security;

import java.util.UUID;

import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import com.elif0luna.supportticket.enums.UserRole;

@Component
public class CurrentUserProvider {
    public CurrentUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new InsufficientAuthenticationException("Authentication is required.");
        }
        try {
            UserRole role = authentication.getAuthorities().stream()
                    .map(authority -> authority.getAuthority())
                    .map(value -> value.startsWith("ROLE_") ? value.substring(5) : value)
                    .map(UserRole::valueOf)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Role claim is missing."));
            return new CurrentUser(
                    Long.valueOf(jwt.getSubject()),
                    role,
                    UUID.fromString(jwt.getClaimAsString("sid")));
        } catch (RuntimeException exception) {
            throw new InsufficientAuthenticationException("The authenticated identity is invalid.", exception);
        }
    }
}
