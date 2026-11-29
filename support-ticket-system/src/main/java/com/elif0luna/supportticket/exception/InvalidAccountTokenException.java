package com.elif0luna.supportticket.exception;

public class InvalidAccountTokenException extends RuntimeException {
    public InvalidAccountTokenException() {
        super("This link is invalid or has expired. Request a new one and try again.");
    }
}
