package com.booking.exception;

// Thrown when PostgreSQL rejects a booking because the slot is taken. Becomes HTTP 409.
public class BookingConflictException extends RuntimeException {

    public BookingConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}