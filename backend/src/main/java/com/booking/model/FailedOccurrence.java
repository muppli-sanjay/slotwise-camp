package com.booking.model;

import java.time.LocalDate;

public record FailedOccurrence(LocalDate date, String reason) {
}