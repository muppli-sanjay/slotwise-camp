package com.booking.exception;

// Thrown when the caller is missing or unknown. Becomes HTTP 401.
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}