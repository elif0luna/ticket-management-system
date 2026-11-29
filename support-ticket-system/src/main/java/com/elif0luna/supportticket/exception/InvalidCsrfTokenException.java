package com.elif0luna.supportticket.exception;

public class InvalidCsrfTokenException extends RuntimeException {
    public InvalidCsrfTokenException() {
        super("Security token is missing or invalid. Reload the page and try again.");
    }
}
