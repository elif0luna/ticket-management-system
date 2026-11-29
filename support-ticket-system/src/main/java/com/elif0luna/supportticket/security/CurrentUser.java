package com.elif0luna.supportticket.security;

import java.util.UUID;

import com.elif0luna.supportticket.enums.UserRole;

public record CurrentUser(Long id, UserRole role, UUID sessionId) {
}
