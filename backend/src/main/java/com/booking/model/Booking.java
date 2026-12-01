package com.booking.model;

import java.time.OffsetDateTime;

// seats = seats of the resource used by this booking (capacity = whole room)
public record Booking(int bookingId, int resourceId, int userId,
                      OffsetDateTime startTime, OffsetDateTime endTime, int seats,
                      BookingStatus status, Integer recurrenceId) {
}