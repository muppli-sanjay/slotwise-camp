package com.booking.controller;

import com.booking.dto.JoinWaitlistRequest;
import com.booking.model.WaitlistEntry;
import com.booking.security.AuthUser;
import com.booking.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class WaitlistController {

    private final BookingService bookingService;

    public WaitlistController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/waitlist")
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistEntry join(@AuthenticationPrincipal AuthUser caller,
                              @Valid @RequestBody JoinWaitlistRequest request) {
        return bookingService.joinWaitlist(new JoinWaitlistRequest(caller.userId(),
                request.resourceId(), request.startTime(), request.endTime(), request.seats()));
    }

    @GetMapping("/resources/{id}/waitlist")
    public List<WaitlistEntry> view(@PathVariable int id) {
        return bookingService.getWaitlist(id);
    }
}