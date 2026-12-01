package com.booking.exception;

// Thrown when a user tries to do something they are not allowed to. Becomes HTTP 403.
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}