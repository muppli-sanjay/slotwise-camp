package com.booking.exception;

// Thrown when a request breaks a business rule. Becomes HTTP 400.
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}