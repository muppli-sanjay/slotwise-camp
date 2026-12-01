package com.booking.model;

import java.time.OffsetDateTime;

public record WaitlistEntry(int waitlistId, int resourceId, int userId,
                            OffsetDateTime start, OffsetDateTime end, int seats,
                            WaitlistStatus status) {
}