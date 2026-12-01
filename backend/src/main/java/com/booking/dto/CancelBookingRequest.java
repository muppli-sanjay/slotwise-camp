package com.booking.dto;

import jakarta.validation.constraints.NotNull;

public record CancelBookingRequest(@NotNull Integer userId) {
}