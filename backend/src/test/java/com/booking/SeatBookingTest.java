package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.booking.dto.CreateBookingRequest;
import com.booking.exception.BookingConflictException;
import com.booking.exception.ValidationException;
import com.booking.model.Booking;
import com.booking.model.Role;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Test resources have capacity 30, so a student may book 1 to 10 seats
class SeatBookingTest extends AbstractIntegrationTest {

    private int resourceId;
    private LocalDate day;

    @BeforeEach
    void setUp() {
        resourceId = createResource();
        day = testDate();
    }

    private Booking book(int userId, int startHour, int endHour, Integer seats) {
        return bookingService.book(new CreateBookingRequest(
                userId, resourceId, at(day, startHour), at(day, endHour), seats));
    }

    @Test
    void studentMustSpecifySeats() {
        int student = createUser(Role.STUDENT);
        assertThrows(ValidationException.class, () -> book(student, 10, 11, null));
    }

    @Test
    void studentCannotTakeMoreThanTheLimit() {
        int student = createUser(Role.STUDENT);
        assertThrows(ValidationException.class, () -> book(student, 10, 11, 11));
    }

    @Test
    void threeStudentsShareOneRoomAndTheFourthIsRejected() {
        for (int i = 0; i < 3; i++) {
            assertNotNull(book(createUser(Role.STUDENT), 10, 12, 10));   // 10 + 10 + 10 = 30
        }
        int fourth = createUser(Role.STUDENT);

        BookingConflictException e = assertThrows(BookingConflictException.class,
                () -> book(fourth, 10, 12, 1));
        assertEquals(true, e.getMessage().contains("fully booked"));
        assertEquals(3, countBookings(resourceId, "CONFIRMED"));
    }

    @Test
    void overbookingIsRejectedAndExactFitIsAccepted() {
        int staffA = createUser(Role.STAFF);
        int staffB = createUser(Role.STAFF);

        book(staffA, 10, 12, 20);
        assertThrows(BookingConflictException.class, () -> book(staffB, 10, 12, 11));
        assertNotNull(book(staffB, 10, 12, 10));   // 20 + 10 = 30 fits exactly
    }

    @Test
    void peakUsageIsUsedNotTheSum() {
        int staffA = createUser(Role.STAFF);
        int staffB = createUser(Role.STAFF);
        int staffC = createUser(Role.STAFF);

        book(staffA, 10, 11, 20);   // 10-11: 20 seats
        book(staffB, 11, 12, 20);   // 11-12: 20 seats (never together with A)

        // 10-12 with 10 seats: the peak is 20 + 10 = 30, which fits. A plain sum
        // (20 + 20 + 10) would wrongly reject it.
        assertNotNull(book(staffC, 10, 12, 10));
        // One more seat would push the peak to 31
        assertThrows(BookingConflictException.class, () -> book(createUser(Role.STAFF), 10, 12, 1));
    }

    @Test
    void tenStudentsRaceForTenSeatsEachOnlyThreeWin() throws Exception {
        int threads = 10;
        int[] users = new int[threads];
        for (int i = 0; i < threads; i++) {
            users[i] = createUser(Role.STUDENT);
        }

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int userId = users[i];
                Callable<Boolean> task = () -> {
                    ready.countDown();
                    go.await();
                    try {
                        book(userId, 10, 12, 10);
                        return true;
                    } catch (BookingConflictException e) {
                        return false;
                    }
                };
                results.add(pool.submit(task));
            }
            ready.await();
            go.countDown();

            int wins = 0;
            for (Future<Boolean> f : results) {
                if (f.get(30, TimeUnit.SECONDS)) {
                    wins++;
                }
            }
            assertEquals(3, wins, "capacity 30 / 10 seats each = exactly 3 winners");
            assertEquals(3, countBookings(resourceId, "CONFIRMED"));
        } finally {
            pool.shutdownNow();
        }
    }
}