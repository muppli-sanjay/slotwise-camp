package com.booking;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.booking.dto.CreateBookingRequest;
import com.booking.exception.ValidationException;
import com.booking.model.Role;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RoleRulesTest extends AbstractIntegrationTest {

    @Test
    void studentCannotBookThreeHours() {
        int resourceId = createResource();
        int student = createUser(Role.STUDENT);
        LocalDate day = testDate();

        // 5 seats is valid for a student, so the duration rule is the one that fires
        ValidationException e = assertThrows(ValidationException.class,
                () -> bookingService.book(new CreateBookingRequest(
                        student, resourceId, at(day, 10), at(day, 13), 5)));
        assertTrue(e.getMessage().contains("STUDENT"));
    }

    @Test
    void staffCanBookThreeHours() {
        int resourceId = createResource();
        int staff = createUser(Role.STAFF);
        LocalDate day = testDate();

        // No seats given, so staff books the whole room
        assertNotNull(bookingService.book(new CreateBookingRequest(
                staff, resourceId, at(day, 10), at(day, 13))));
    }
}