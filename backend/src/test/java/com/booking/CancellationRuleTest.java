package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.booking.dto.CreateBookingRequest;
import com.booking.exception.BookingConflictException;
import com.booking.exception.ValidationException;
import com.booking.model.Booking;
import com.booking.model.ResourceType;
import com.booking.model.Role;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CancellationRuleTest extends AbstractIntegrationTest {

    private int resourceId;
    private int owner;
    private int admin;

    @BeforeEach
    void setUp() {
        resourceId = createResource();
        owner = createUser(Role.STAFF);
        admin = createUser(Role.ADMIN);
    }

    // Direct insert, so the booking may start at any time (the trigger still runs)
    private int insertBooking(OffsetDateTime start, OffsetDateTime end) {
        return jdbc.queryForObject(
                "INSERT INTO bookings (resource_id, user_id, during, seats) "
              + "VALUES (?, ?, tstzrange(?::timestamptz, ?::timestamptz, '[)'), 5) "
              + "RETURNING booking_id",
                Integer.class, resourceId, owner, start, end);
    }

    @Test
    void cancelTwoHoursBeforeIsAllowed() {
        OffsetDateTime start = OffsetDateTime.now().plusHours(2);
        int id = insertBooking(start, start.plusHours(1));

        bookingService.cancel(id, owner);

        assertEquals(1, countBookings(resourceId, "CANCELLED"));
    }

    @Test
    void cancelThirtyMinutesBeforeIsRejected() {
        OffsetDateTime start = OffsetDateTime.now().plusMinutes(30);
        int id = insertBooking(start, start.plusHours(1));

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.cancel(id, owner));
        assertTrue(e.getMessage().contains("closed at"));
        assertEquals(1, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void cancelAfterItStartedIsRejected() {
        OffsetDateTime start = OffsetDateTime.now().minusMinutes(30);
        int id = insertBooking(start, start.plusHours(1));

        assertThrows(ValidationException.class, () -> bookingService.cancel(id, owner));
    }

    @Test
    void adminIsExemptFromTheCutoff() {
        OffsetDateTime start = OffsetDateTime.now().plusMinutes(30);
        int id = insertBooking(start, start.plusHours(1));

        bookingService.cancel(id, admin);   // no exception

        assertEquals(1, countBookings(resourceId, "CANCELLED"));
    }

    @Test
    void nobodyCanCancelABookingThatAlreadyEnded() {
        OffsetDateTime start = OffsetDateTime.now().minusHours(3);
        int id = insertBooking(start, start.plusHours(1));

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.cancel(id, admin));
        assertTrue(e.getMessage().contains("already ended"));
    }

    @Test
    void studentBooksAProjectorWithoutSeatsAndNobodyElseCanShareIt() {
        int projector = createResource(ResourceType.EQUIPMENT, 1);
        int student = createUser(Role.STUDENT);
        int other = createUser(Role.STUDENT);
        LocalDate day = testDate();

        Booking booking = bookingService.book(new CreateBookingRequest(
                student, projector, at(day, 10), at(day, 12)));   // no seats given
        assertNotNull(booking);
        assertEquals(1, booking.seats());

        assertThrows(BookingConflictException.class, () -> bookingService.book(
                new CreateBookingRequest(other, projector, at(day, 11), at(day, 13))));
    }
}