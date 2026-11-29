package com.elif0luna.supportticket.service;

import com.elif0luna.supportticket.dto.auth.LoginRequest;
import com.elif0luna.supportticket.dto.auth.AuthTokens;
import com.elif0luna.supportticket.dto.user.UserResponse;

public interface AuthService {
    AuthTokens login(LoginRequest request, String userAgent, String ipAddress);

    AuthTokens refresh(String refreshToken);
    void logoutCurrentSession();
    void logoutAllSessions();
    void requestPasswordReset(String email);
    void completePasswordReset(String token, String newPassword);
    void requestEmailVerification(String email);
    void verifyEmail(String token);
    UserResponse currentUser();
}
