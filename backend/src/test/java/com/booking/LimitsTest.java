package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.booking.dto.BookWeeklyRequest;
import com.booking.dto.CreateBookingRequest;
import com.booking.exception.ValidationException;
import com.booking.model.Booking;
import com.booking.model.Role;
import com.booking.service.BookingService;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LimitsTest extends AbstractIntegrationTest {

    private int resourceId;
    private LocalDate day;

    @BeforeEach
    void setUp() {
        resourceId = createResource();   // capacity 30
        day = testDate();
    }

    private Booking bookOneSeat(int userId, LocalDate date, int startHour) {
        return bookingService.book(new CreateBookingRequest(
                userId, resourceId, at(date, startHour), at(date, startHour + 1), 1));
    }

    @Test
    void studentDailyLimitIsTwo() {
        int student = createUser(Role.STUDENT);
        bookOneSeat(student, day, 8);
        bookOneSeat(student, day, 9);

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookOneSeat(student, day, 10));
        assertTrue(e.getMessage().contains("Daily limit"));
    }

    @Test
    void staffDailyLimitIsFour() {
        int staff = createUser(Role.STAFF);
        for (int hour = 8; hour < 12; hour++) {
            assertNotNull(bookOneSeat(staff, day, hour));
        }
        ValidationException e = assertThrows(ValidationException.class,
                () -> bookOneSeat(staff, day, 12));
        assertTrue(e.getMessage().contains("Daily limit"));
    }

    @Test
    void studentMonthlyLimitIsTwenty() {
        int student = createUser(Role.STUDENT);
        // 20 bookings already made this month: 4 hours a day on 5 different days
        for (int d = 0; d < 5; d++) {
            for (int hour = 8; hour < 12; hour++) {
                jdbc.update("INSERT INTO bookings (resource_id, user_id, during, seats) "
                        + "VALUES (?, ?, tstzrange(?::timestamptz, ?::timestamptz, '[)'), 1)",
                        resourceId, student, at(day.plusDays(d), hour), at(day.plusDays(d), hour + 1));
            }
        }

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookOneSeat(student, day.plusDays(6), 10));
        assertTrue(e.getMessage().contains("Monthly limit"));
    }

    // Your case: 4 bookings made today for 4 different dates, then a 5th for another date
    @Test
    void limitCountsBookingsMadeTodayNotTheBookingDate() {
        int staff = createUser(Role.STAFF);
        for (int i = 0; i < 4; i++) {
            assertNotNull(bookOneSeat(staff, day.plusDays(i), 10));
        }
        ValidationException e = assertThrows(ValidationException.class,
                () -> bookOneSeat(staff, day.plusDays(5), 10));
        assertTrue(e.getMessage().contains("Daily limit"));
    }

    @Test
    void aRecurringSeriesCountsAsOneBooking() {
        int student = createUser(Role.STUDENT);
        LocalDate start = LocalDate.now(BookingService.CAMPUS_ZONE).plusDays(2);
        bookingService.bookWeekly(new BookWeeklyRequest(student, resourceId, start,
                LocalTime.of(10, 0), LocalTime.of(11, 0), 4, 1));

        assertNotNull(bookOneSeat(student, day, 14));   // the series used 1 of 2
        ValidationException e = assertThrows(ValidationException.class,
                () -> bookOneSeat(student, day, 16));
        assertTrue(e.getMessage().contains("Daily limit"));
    }
    @Test
    void cannotBookBeyondTheWindow() {
        int student = createUser(Role.STUDENT);
        LocalDate tooFar = LocalDate.now(BookingService.CAMPUS_ZONE).plusDays(31);

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookOneSeat(student, tooFar, 10));
        assertTrue(e.getMessage().contains("days ahead"));
    }

    @Test
    void recurringSeriesMustEndInsideTheWindow() {
        int staff = createUser(Role.STAFF);
        LocalDate start = LocalDate.now(BookingService.CAMPUS_ZONE).plusDays(10);

        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.bookWeekly(new BookWeeklyRequest(staff, resourceId, start,
                        LocalTime.of(10, 0), LocalTime.of(12, 0), 5)));
        assertTrue(e.getMessage().contains("at most"));
    }

    @Test
    void adminHasNoDailyLimit() {
        int admin = createUser(Role.ADMIN);
        for (int hour = 8; hour < 13; hour++) {   // five bookings on one day
            assertNotNull(bookingService.book(new CreateBookingRequest(
                    admin, resourceId, at(day, hour), at(day, hour + 1), 1)));
        }
        assertEquals(5, countBookings(resourceId, "CONFIRMED"));
    }
}