package com.booking.model;

import java.util.List;

// committed = true  -> the whole series was saved
// committed = false -> nothing was saved, failedDates says why
public record RecurringBookingResult(boolean committed, Integer recurrenceId,
                                     List<Booking> bookings, List<FailedOccurrence> failedDates) {
}