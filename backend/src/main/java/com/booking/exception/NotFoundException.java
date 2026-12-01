package com.booking.exception;

// Thrown when a requested row does not exist. Becomes HTTP 404.
// Unchecked (extends RuntimeException), so methods do not need "throws".
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}