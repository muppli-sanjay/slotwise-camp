package com.booking.service;

import com.booking.model.Role;

// All per-role numbers live here, so the service and the /api/rules endpoint agree
public final class BookingLimits {

    private BookingLimits() { }

    public static int dailyLimit(Role role) {
        return switch (role) {
            case STUDENT -> 2;
            case STAFF -> 4;
            case ADMIN -> Integer.MAX_VALUE;
        };
    }

    public static int monthlyLimit(Role role) {
        return switch (role) {
            case STUDENT -> 20;
            case STAFF -> 30;
            case ADMIN -> Integer.MAX_VALUE;
        };
    }

    public static int advanceDays(Role role) {
        return role == Role.ADMIN ? 90 : 30;
    }

    public static int maxDurationHours(Role role) {
        return role == Role.STUDENT ? 2 : 4;
    }
}