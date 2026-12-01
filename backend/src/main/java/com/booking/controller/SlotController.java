package com.booking.controller;

import com.booking.model.TimeSlot;
import com.booking.service.BookingService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.booking.security.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/resources")
public class SlotController {

    private final BookingService bookingService;

    public SlotController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/{id}/slots")
    public List<TimeSlot> slots(@AuthenticationPrincipal AuthUser caller,@PathVariable int id,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)LocalDate date,@RequestParam(defaultValue = "1") int seats) {
        bookingService.checkWithinWindow(date, caller.role());
        return bookingService.findAvailableSlots(id, date, seats);
    }
}