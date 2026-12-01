package com.booking.controller;

import com.booking.dto.BookWeeklyRequest;
import com.booking.dto.CreateBookingRequest;
import com.booking.model.Booking;
import com.booking.model.CancellationResult;
import com.booking.model.RecurringBookingResult;
import com.booking.security.AuthUser;
import com.booking.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Booking book(@AuthenticationPrincipal AuthUser caller,@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.book(new CreateBookingRequest(caller.userId(),
            request.resourceId(), request.startTime(), request.endTime(), request.seats()));
    }

    @PostMapping("/recurring")
    public ResponseEntity<RecurringBookingResult> bookWeekly(
            @AuthenticationPrincipal AuthUser caller,
            @Valid @RequestBody BookWeeklyRequest request) {
        RecurringBookingResult result = bookingService.bookWeekly(new BookWeeklyRequest(
                caller.userId(), request.resourceId(), request.firstDate(),
                request.startTime(), request.endTime(), request.weeks(), request.seats()));
        HttpStatus status = result.committed() ? HttpStatus.CREATED : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(result);
    }

    @PostMapping("/{id}/cancel")
    public CancellationResult cancel(@AuthenticationPrincipal AuthUser caller, @PathVariable int id) {
        return bookingService.cancel(id, caller.userId());
    }

    @GetMapping("/{id}")
    public Booking get(@PathVariable int id) {
        return bookingService.getById(id);
    }

    @GetMapping
    public List<Booking> list(@RequestParam(required = false) Integer resourceId) {
        return bookingService.findAll(resourceId);
    }
}