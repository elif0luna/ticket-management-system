package com.elif0luna.supportticket.controller;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.elif0luna.supportticket.dto.auth.AccountTokenRequest;
import com.elif0luna.supportticket.dto.auth.AuthTokens;
import com.elif0luna.supportticket.dto.auth.EmailRequest;
import com.elif0luna.supportticket.dto.auth.LoginRequest;
import com.elif0luna.supportticket.dto.auth.PasswordResetCompleteRequest;
import com.elif0luna.supportticket.dto.auth.PasswordResetRequest;
import com.elif0luna.supportticket.dto.auth.TokenResponse;
import com.elif0luna.supportticket.dto.user.UserResponse;
import com.elif0luna.supportticket.exception.InvalidCsrfTokenException;
import com.elif0luna.supportticket.response.ApiResponse;
import com.elif0luna.supportticket.security.JwtService;
import com.elif0luna.supportticket.service.AuthService;
import com.elif0luna.supportticket.util.ResponseUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private static final String REFRESH_COOKIE = "REFRESH_TOKEN";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";

    private final AuthService authService;
    private final JwtService jwtService;
    private final boolean secureCookies;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            @Value("${app.security.cookies.secure:true}") boolean secureCookies) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.secureCookies = secureCookies;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<TokenResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthTokens tokens = authService.login(
                request,
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr());
        setSessionCookies(httpRequest, httpResponse, tokens.refreshToken());
        httpResponse.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return ResponseUtils.getResponse(
                HttpStatus.OK,
                "Login successful",
                new TokenResponse(tokens.accessToken(), "Bearer", tokens.expiresIn()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest request,
            HttpServletResponse response,
            @RequestHeader(name = "X-XSRF-TOKEN", required = false) String csrfHeader) {
        validateCsrf(request, csrfHeader);
        AuthTokens tokens = authService.refresh(refreshToken);
        setSessionCookies(request, response, tokens.refreshToken());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return ResponseUtils.getResponse(
                HttpStatus.OK,
                "Session refreshed",
                new TokenResponse(tokens.accessToken(), "Bearer", tokens.expiresIn()));
    }

    @PostMapping("/logout")
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT", "ROLE_EMPLOYEE"})
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            @RequestHeader(name = "X-XSRF-TOKEN", required = false) String csrfHeader) {
        validateCsrf(request, csrfHeader);
        authService.logoutCurrentSession();
        clearSessionCookies(request, response);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return ResponseUtils.getResponse(HttpStatus.OK, "Signed out", null);
    }

    @PostMapping("/logout-all")
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT", "ROLE_EMPLOYEE"})
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            HttpServletRequest request,
            HttpServletResponse response,
            @RequestHeader(name = "X-XSRF-TOKEN", required = false) String csrfHeader) {
        validateCsrf(request, csrfHeader);
        authService.logoutAllSessions();
        clearSessionCookies(request, response);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return ResponseUtils.getResponse(HttpStatus.OK, "Signed out from all sessions", null);
    }

    @PostMapping("/password/reset/request")
    public ResponseEntity<ApiResponse<Void>> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        authService.requestPasswordReset(request.getEmail());
        return ResponseUtils.getResponse(
                HttpStatus.OK,
                "If the account exists, password reset instructions have been sent.",
                null);
    }

    @PostMapping("/password/reset/complete")
    public ResponseEntity<ApiResponse<Void>> completePasswordReset(
            @Valid @RequestBody PasswordResetCompleteRequest request) {
        authService.completePasswordReset(request.getToken(), request.getNewPassword());
        return ResponseUtils.getResponse(HttpStatus.OK, "Password reset successfully", null);
    }

    @PostMapping("/email-verification/request")
    public ResponseEntity<ApiResponse<Void>> requestEmailVerification(@Valid @RequestBody EmailRequest request) {
        authService.requestEmailVerification(request.getEmail());
        return ResponseUtils.getResponse(
                HttpStatus.OK,
                "If the account requires verification, instructions have been sent.",
                null);
    }

    @PostMapping("/email-verification/confirm")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@Valid @RequestBody AccountTokenRequest request) {
        authService.verifyEmail(request.getToken());
        return ResponseUtils.getResponse(HttpStatus.OK, "Email verified successfully", null);
    }

    @GetMapping("/me")
    @Secured({"ROLE_ADMIN", "ROLE_SUPPORT", "ROLE_EMPLOYEE"})
    public ResponseEntity<ApiResponse<UserResponse>> currentUser() {
        return ResponseUtils.getResponse(HttpStatus.OK, "Account retrieved successfully", authService.currentUser());
    }

    private void setSessionCookies(HttpServletRequest request, HttpServletResponse response, String refreshToken) {
        String authPath = request.getContextPath() + "/auth";
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE, refreshToken)
                .httpOnly(true)
                .secure(secureCookies)
                .sameSite("Strict")
                .path(authPath)
                .maxAge(Duration.ofSeconds(jwtService.getRefreshTokenTtlSeconds()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());

        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE, Base64.getUrlEncoder().withoutPadding().encodeToString(random))
                .httpOnly(false)
                .secure(secureCookies)
                .sameSite("Strict")
                .path("/")
                .maxAge(Duration.ofSeconds(jwtService.getRefreshTokenTtlSeconds()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    private void clearSessionCookies(HttpServletRequest request, HttpServletResponse response) {
        String authPath = request.getContextPath() + "/auth";
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true).secure(secureCookies).sameSite("Strict").path(authPath).maxAge(Duration.ZERO).build().toString());
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(CSRF_COOKIE, "")
                .httpOnly(false).secure(secureCookies).sameSite("Strict").path("/").maxAge(Duration.ZERO).build().toString());
    }

    private void validateCsrf(HttpServletRequest request, String header) {
        String cookie = request.getCookies() == null ? null : Arrays.stream(request.getCookies())
                .filter(value -> CSRF_COOKIE.equals(value.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
        if (header == null || cookie == null
                || !MessageDigest.isEqual(header.getBytes(StandardCharsets.UTF_8), cookie.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidCsrfTokenException();
        }
    }
}
