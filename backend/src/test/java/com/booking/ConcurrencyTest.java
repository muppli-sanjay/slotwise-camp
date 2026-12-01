package com.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.booking.dto.CreateBookingRequest;
import com.booking.exception.BookingConflictException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ConcurrencyTest extends AbstractIntegrationTest {

    private static final int THREADS = 10;

    @Test
    void tenThreadsBookSameSlotExactlyOneWins() throws Exception {
        int resourceId = createResource();
        int[] userIds = new int[THREADS];
        for (int i = 0; i < THREADS; i++) {
            userIds[i] = createUser();
        }

        LocalDate day = testDate();
        OffsetDateTime start = at(day, 10);
        OffsetDateTime end = at(day, 12);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch allReady = new CountDownLatch(THREADS);   // threads signal "I am ready"
        CountDownLatch startSignal = new CountDownLatch(1);      // main releases all at once

        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                final int userId = userIds[i];
                Callable<String> task = () -> {
                    allReady.countDown();
                    startSignal.await();
                    try {
                        bookingService.book(new CreateBookingRequest(userId, resourceId, start, end));
                        return "SUCCESS";
                    } catch (BookingConflictException e) {
                        return "CONFLICT";
                    }
                };
                results.add(pool.submit(task));
            }

            allReady.await();          // wait until all 10 threads are at the starting line
            startSignal.countDown();   // GO

            int successes = 0;
            int conflicts = 0;
            for (Future<String> future : results) {
                // get() rethrows any unexpected exception from a thread, which fails the test
                String outcome = future.get(30, TimeUnit.SECONDS);
                if (outcome.equals("SUCCESS")) {
                    successes++;
                } else {
                    conflicts++;
                }
            }

            assertEquals(1, successes, "exactly one thread must win");
            assertEquals(THREADS - 1, conflicts, "all other threads must get a conflict");
            assertEquals(1, countBookings(resourceId, "CONFIRMED"),
                    "the database must hold exactly one confirmed booking");
        } finally {
            pool.shutdownNow();
        }
    }
}