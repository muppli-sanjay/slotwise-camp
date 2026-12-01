package com.booking.controller;

import com.booking.dto.RulesResponse;
import com.booking.security.AuthUser;
import com.booking.service.BookingService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rules")
public class RulesController {

    private final BookingService bookingService;

    public RulesController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public RulesResponse myRules(@AuthenticationPrincipal AuthUser caller) {
        return bookingService.rulesFor(caller.userId());
    }
}