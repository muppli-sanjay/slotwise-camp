package com.booking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record BookWeeklyRequest(
        Integer userId,
        @NotNull Integer resourceId,
        @NotNull LocalDate firstDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @Min(2) @Max(26) int weeks,
        Integer seats) {

    public BookWeeklyRequest(Integer userId, Integer resourceId, LocalDate firstDate,LocalTime startTime, LocalTime endTime, int weeks) {
        this(userId, resourceId, firstDate, startTime, endTime, weeks, null);
    }
}