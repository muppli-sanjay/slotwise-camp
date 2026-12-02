package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.booking.dto.CreateBookingRequest;
import com.booking.exception.BookingConflictException;
import com.booking.exception.ForbiddenException;
import com.booking.exception.NotFoundException;
import com.booking.exception.ValidationException;
import com.booking.model.Booking;
import com.booking.model.BookingStatus;
import com.booking.model.Role;
import com.booking.model.TimeSlot;
import com.booking.service.BookingService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Core booking rules. Test resources have capacity 30.
class BookingServiceTest extends AbstractIntegrationTest {

    private int resourceId;
    private int staff;
    private LocalDate day;

    @BeforeEach
    void setUp() {
        resourceId = createResource();
        staff = createUser(Role.STAFF);
        day = testDate();
    }

    // No seats given, so staff book the whole room
    private Booking book(int userId, int startHour, int endHour) {
        return bookingService.book(new CreateBookingRequest(
                userId, resourceId, at(day, startHour), at(day, endHour)));
    }

    @Test
    void staffBookingWithoutSeatsTakesTheWholeRoom() {
        Booking booking = book(staff, 10, 12);

        assertEquals(30, booking.seats());
        assertEquals(BookingStatus.CONFIRMED, booking.status());
        assertNull(booking.recurrenceId());
        assertEquals(1, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void endMustBeAfterStart() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> book(staff, 12, 10));
        assertTrue(e.getMessage().contains("after"));
        assertEquals(0, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void cannotBookInThePast() {
        LocalDate yesterday = LocalDate.now(BookingService.CAMPUS_ZONE).minusDays(1);

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.book(new CreateBookingRequest(
                        staff, resourceId, at(yesterday, 10), at(yesterday, 11))));
        assertTrue(e.getMessage().contains("past"));
    }

    @Test
    void bookingMustBeInsideOperatingHours() {
        ValidationException early = assertThrows(ValidationException.class,
                () -> book(staff, 7, 9));
        assertTrue(early.getMessage().contains("between"));

        ValidationException late = assertThrows(ValidationException.class,
                () -> book(staff, 19, 21));
        assertTrue(late.getMessage().contains("between"));
    }

    @Test
    void bookingMustStartAndEndOnTheSameDay() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.book(new CreateBookingRequest(
                        staff, resourceId, at(day, 18), at(day.plusDays(1), 9))));
        assertTrue(e.getMessage().contains("same day"));
    }

    @Test
    void staffCannotBookLongerThanFourHours() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> book(staff, 8, 13));
        assertTrue(e.getMessage().contains("Maximum booking duration"));
    }

    @Test
    void inactiveResourceCannotBeBooked() {
        jdbc.update("UPDATE resources SET active = FALSE WHERE resource_id = ?", resourceId);

        ValidationException e = assertThrows(ValidationException.class,
                () -> book(staff, 10, 12));
        assertTrue(e.getMessage().contains("not active"));
    }

    @Test
    void unknownResourceAndUnknownUserAreNotFound() {
        assertThrows(NotFoundException.class,
                () -> bookingService.book(new CreateBookingRequest(
                        staff, 999_999_999, at(day, 10), at(day, 11))));
        assertThrows(NotFoundException.class,
                () -> bookingService.book(new CreateBookingRequest(
                        999_999_999, resourceId, at(day, 10), at(day, 11))));
    }

    @Test
    void overlappingWholeRoomBookingIsRejected() {
        book(staff, 10, 12);
        int other = createUser(Role.STAFF);

        BookingConflictException e = assertThrows(BookingConflictException.class,
                () -> book(other, 11, 13));
        assertTrue(e.getMessage().contains("already booked"));
        assertEquals(1, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void backToBackBookingsAreAllowed() {
        book(staff, 10, 12);
        int other = createUser(Role.STAFF);

        book(other, 12, 14);   // starts exactly when the first one ends

        assertEquals(2, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void cancelledBookingFreesTheSlot() {
        Booking first = book(staff, 10, 12);
        bookingService.cancel(first.bookingId(), staff);
        int other = createUser(Role.STAFF);

        book(other, 10, 12);

        assertEquals(1, countBookings(resourceId, "CANCELLED"));
        assertEquals(1, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void freeSlotsSkipTheBookedTime() {
        book(staff, 10, 12);

        List<TimeSlot> slots = bookingService.findAvailableSlots(resourceId, day);

        assertEquals(2, slots.size());
        assertEquals(8, slots.get(0).start().getHour());
        assertEquals(10, slots.get(0).end().getHour());
        assertEquals(12, slots.get(1).start().getHour());
        assertEquals(20, slots.get(1).end().getHour());
        assertEquals(30, slots.get(0).seatsFree());
    }

    @Test
    void onlyTheOwnerOrAnAdminCanCancel() {
        Booking booking = book(staff, 10, 12);
        int other = createUser(Role.STAFF);
        int admin = createUser(Role.ADMIN);

        assertThrows(ForbiddenException.class,
                () -> bookingService.cancel(booking.bookingId(), other));

        bookingService.cancel(booking.bookingId(), admin);
        assertEquals(1, countBookings(resourceId, "CANCELLED"));
    }

    @Test
    void cancellingTwiceIsRejected() {
        Booking booking = book(staff, 10, 12);
        bookingService.cancel(booking.bookingId(), staff);

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.cancel(booking.bookingId(), staff));
        assertTrue(e.getMessage().contains("already cancelled"));
    }
}
