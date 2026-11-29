package com.elif0luna.supportticket.dto.auth;

public record AuthTokens(String accessToken, String refreshToken, long expiresIn) {
}
