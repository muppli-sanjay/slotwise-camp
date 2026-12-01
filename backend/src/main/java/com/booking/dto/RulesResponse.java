package com.booking.dto;

import com.booking.model.Role;
import java.time.LocalDate;

public record RulesResponse(Role role, int maxDurationHours,
                            Integer dailyLimit, Integer monthlyLimit,
                            int usedToday, int usedThisMonth,
                            int advanceDays, LocalDate lastBookableDate,
                            int cancelCutoffMinutes) {
}