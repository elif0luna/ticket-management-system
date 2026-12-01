package com.elif0luna.supportticket.exception;

public class EmailDeliveryException extends RuntimeException {
    public EmailDeliveryException(Throwable cause) {
        super("Email delivery is unavailable. Try again later.");
    }


}
