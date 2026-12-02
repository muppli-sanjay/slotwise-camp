package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.booking.dto.BookWeeklyRequest;
import com.booking.dto.CreateBookingRequest;
import com.booking.exception.ValidationException;
import com.booking.model.FailedOccurrence;
import com.booking.model.RecurringBookingResult;
import com.booking.model.Role;
import com.booking.service.BookingService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Weekly series are all-or-nothing. Test resources have capacity 30.
class RecurringBookingTest extends AbstractIntegrationTest {

    private int resourceId;
    private LocalDate firstDate;

    @BeforeEach
    void setUp() {
        resourceId = createResource();
        firstDate = testDate();   // today + 3 days; 4 weeks still end inside the 30-day window
    }

    // Every week 10:00 to 12:00. seats = null means the whole room.
    private BookWeeklyRequest weekly(int userId, int weeks, Integer seats) {
        return new BookWeeklyRequest(userId, resourceId, firstDate,
                LocalTime.of(10, 0), LocalTime.of(12, 0), weeks, seats);
    }

    // Another user takes the whole room in one week of the series
    private void blockWeek(int weekIndex) {
        LocalDate date = firstDate.plusWeeks(weekIndex);
        bookingService.book(new CreateBookingRequest(
                createUser(Role.STAFF), resourceId, at(date, 10), at(date, 12)));
    }

    @Test
    void weeklySeriesCreatesOneBookingPerWeek() {
        int staff = createUser(Role.STAFF);
        int groupsBefore = countRecurrenceGroups();

        RecurringBookingResult result = bookingService.bookWeekly(weekly(staff, 4, null));

        assertTrue(result.committed());
        assertEquals(4, result.bookings().size());
        assertTrue(result.failedDates().isEmpty());
        assertNotNull(result.recurrenceId());
        assertEquals(4, countRecurringBookings(resourceId));
        assertEquals(groupsBefore + 1, countRecurrenceGroups());
        assertEquals(4, jdbc.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE recurrence_id = ?",
                Integer.class, result.recurrenceId()));
        assertEquals(firstDate.plusWeeks(3), result.bookings().get(3).startTime()
                .atZoneSameInstant(BookingService.CAMPUS_ZONE).toLocalDate());
    }

    @Test
    void oneConflictRollsBackTheWholeSeries() {
        blockWeek(2);
        int staff = createUser(Role.STAFF);
        int groupsBefore = countRecurrenceGroups();

        RecurringBookingResult result = bookingService.bookWeekly(weekly(staff, 4, null));

        assertFalse(result.committed());
        assertNull(result.recurrenceId());
        assertTrue(result.bookings().isEmpty());
        assertEquals(1, result.failedDates().size());
        assertEquals(firstDate.plusWeeks(2), result.failedDates().get(0).date());
        // nothing of the series was saved, only the blocking booking exists
        assertEquals(0, countRecurringBookings(resourceId));
        assertEquals(groupsBefore, countRecurrenceGroups());
        assertEquals(1, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void everyConflictingDateIsListed() {
        blockWeek(1);
        blockWeek(3);
        int staff = createUser(Role.STAFF);

        RecurringBookingResult result = bookingService.bookWeekly(weekly(staff, 4, null));

        assertFalse(result.committed());
        List<LocalDate> failed = result.failedDates().stream()
                .map(FailedOccurrence::date).toList();
        assertEquals(List.of(firstDate.plusWeeks(1), firstDate.plusWeeks(3)), failed);
    }

    @Test
    void seriesShareTheRoomByCapacityUntilItIsFull() {
        int a = createUser(Role.STAFF);
        int b = createUser(Role.STAFF);
        int c = createUser(Role.STAFF);

        assertTrue(bookingService.bookWeekly(weekly(a, 3, 15)).committed());
        assertTrue(bookingService.bookWeekly(weekly(b, 3, 15)).committed());   // 15 + 15 = 30

        RecurringBookingResult result = bookingService.bookWeekly(weekly(c, 3, 1));

        assertFalse(result.committed());
        assertEquals(3, result.failedDates().size());
        assertEquals("Not enough free seats", result.failedDates().get(0).reason());
        assertEquals(6, countRecurringBookings(resourceId));
    }

    @Test
    void seriesCannotStartInThePast() {
        int staff = createUser(Role.STAFF);
        LocalDate past = LocalDate.now(BookingService.CAMPUS_ZONE).minusDays(7);

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.bookWeekly(new BookWeeklyRequest(staff, resourceId, past,
                        LocalTime.of(10, 0), LocalTime.of(12, 0), 3)));
        assertTrue(e.getMessage().contains("past"));
        assertEquals(0, countRecurringBookings(resourceId));
    }
}
