package com.elif0luna.supportticket.exception;

public class RefreshTokenReuseException extends RuntimeException {
    public RefreshTokenReuseException() {
        super("Your session was revoked after a refresh token reuse was detected. Sign in again.");
    }
}
