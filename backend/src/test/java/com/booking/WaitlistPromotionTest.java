package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.booking.dto.CreateBookingRequest;
import com.booking.dto.JoinWaitlistRequest;
import com.booking.model.Booking;
import com.booking.model.CancellationResult;
import com.booking.model.WaitlistEntry;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WaitlistPromotionTest extends AbstractIntegrationTest {

    private int resourceId;
    private int userA;
    private int userB;
    private int userC;
    private LocalDate day;

    @BeforeEach
    void setUp() {
        resourceId = createResource();
        userA = createUser();
        userB = createUser();
        userC = createUser();
        day = testDate();
    }

    @Test
    void cancelPromotesTheFirstWaitingUserOnly() {
        Booking booking = bookingService.book(
                new CreateBookingRequest(userA, resourceId, at(day, 10), at(day, 12)));
        bookingService.joinWaitlist(
                new JoinWaitlistRequest(userB, resourceId, at(day, 10), at(day, 12)));   // first
        bookingService.joinWaitlist(
                new JoinWaitlistRequest(userC, resourceId, at(day, 10), at(day, 12)));   // second

        CancellationResult result = bookingService.cancel(booking.bookingId(), userA);

        // B got the slot
        assertEquals(1, result.promotedBookings().size());
        assertEquals(userB, result.promotedBookings().get(0).userId());
        assertEquals(1, countBookings(resourceId, "CONFIRMED"));

        // C is still waiting, because the slot is taken again
        List<WaitlistEntry> stillWaiting = bookingService.getWaitlist(resourceId);
        assertEquals(1, stillWaiting.size());
        assertEquals(userC, stillWaiting.get(0).userId());
    }

    @Test
    void cancelWithNobodyWaitingPromotesNobody() {
        Booking booking = bookingService.book(
                new CreateBookingRequest(userA, resourceId, at(day, 10), at(day, 12)));

        CancellationResult result = bookingService.cancel(booking.bookingId(), userA);

        assertTrue(result.promotedBookings().isEmpty());
        assertEquals(1, countBookings(resourceId, "CANCELLED"));
    }
}