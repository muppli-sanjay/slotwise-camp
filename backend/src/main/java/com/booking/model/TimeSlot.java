package com.booking.model;

import java.time.OffsetDateTime;

// A free period. seatsFree = the smallest number of free seats during the slot.
public record TimeSlot(OffsetDateTime start, OffsetDateTime end, int seatsFree) {
}