package com.booking.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record CreateBookingRequest(
        Integer userId,
        @NotNull Integer resourceId,
        @NotNull OffsetDateTime startTime,
        @NotNull OffsetDateTime endTime,
        Integer seats) {

    public CreateBookingRequest(Integer userId, Integer resourceId,OffsetDateTime startTime, OffsetDateTime endTime) {
        this(userId, resourceId, startTime, endTime, null);
    }
}