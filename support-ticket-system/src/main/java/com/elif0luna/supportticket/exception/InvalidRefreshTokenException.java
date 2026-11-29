package com.elif0luna.supportticket.exception;

public class InvalidRefreshTokenException extends RuntimeException {
    public InvalidRefreshTokenException() {
        super("Your session has expired. Sign in again.");
    }
}
