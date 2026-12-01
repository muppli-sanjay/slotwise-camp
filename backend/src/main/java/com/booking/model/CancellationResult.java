package com.booking.model;

import java.util.List;

// promotedBookings is empty when nobody was waiting (or nobody could be promoted)
public record CancellationResult(Booking cancelledBooking, List<Booking> promotedBookings) {
}