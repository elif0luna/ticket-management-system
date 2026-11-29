package com.elif0luna.supportticket.dto.auth;

import java.time.Instant;

import com.elif0luna.supportticket.enums.UserRole;

public record InvitationDetails(
        String firstName,
        String lastName,
        String email,
        String department,
        UserRole role,
        Instant expiresAt) {
}
