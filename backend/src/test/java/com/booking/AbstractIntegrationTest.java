package com.booking;

import com.booking.model.Resource;
import com.booking.model.ResourceType;
import com.booking.model.Role;
import com.booking.model.User;
import com.booking.repository.ResourceRepository;
import com.booking.repository.UserRepository;
import com.booking.service.BookingService;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

// Base class for all tests. Starts the whole Spring app with the "local" profile
// (which holds your DB password) and cleans up what each test created.
@SpringBootTest
@ActiveProfiles("local")
abstract class AbstractIntegrationTest {

    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected BookingService bookingService;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected ResourceRepository resourceRepository;

    private final List<Integer> userIds = new ArrayList<>();
    private final List<Integer> resourceIds = new ArrayList<>();

    // A random suffix keeps the unique email / resource name from clashing
    protected int createUser(Role role) {
        User saved = userRepository.insert(
                new User(0, "Test User", "t-" + UUID.randomUUID() + "@test.local", role));
        userIds.add(saved.userId());
        return saved.userId();
    }

    protected int createUser() {
        return createUser(Role.STAFF);
    }

    protected int createResource() {
        return createResource(ResourceType.LAB, 30);
    }

    protected int createResource(ResourceType type, int capacity) {
        Resource saved = resourceRepository.insert(
                new Resource(0, "Test Room " + UUID.randomUUID(), type, capacity, true));
        resourceIds.add(saved.resourceId());
        return saved.resourceId();
    }
    protected LocalDate testDate() {
        return LocalDate.now(BookingService.CAMPUS_ZONE).plusDays(3);
    }

    protected OffsetDateTime at(LocalDate date, int hour) {
        return date.atTime(hour, 0).atZone(BookingService.CAMPUS_ZONE).toOffsetDateTime();
    }

    protected int countBookings(int resourceId, String status) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE resource_id = ? AND status = ?",
                Integer.class, resourceId, status);
    }

    protected int countRecurringBookings(int resourceId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE resource_id = ? AND recurrence_id IS NOT NULL",
                Integer.class, resourceId);
    }

    protected int countRecurrenceGroups() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM recurrence_groups", Integer.class);
    }

    // Deletes everything the test created. Order matters: children before parents.
    @AfterEach
    void cleanUp() {
        for (int resourceId : resourceIds) {
            List<Integer> recurrenceIds = jdbc.queryForList(
                    "SELECT DISTINCT recurrence_id FROM bookings "
                  + "WHERE resource_id = ? AND recurrence_id IS NOT NULL",
                    Integer.class, resourceId);

            jdbc.update("DELETE FROM waitlist WHERE resource_id = ?", resourceId);
            jdbc.update("DELETE FROM bookings WHERE resource_id = ?", resourceId);
            for (int recurrenceId : recurrenceIds) {
                jdbc.update("DELETE FROM recurrence_groups WHERE recurrence_id = ?", recurrenceId);
            }
            jdbc.update("DELETE FROM resources WHERE resource_id = ?", resourceId);
        }
        for (int userId : userIds) {
            jdbc.update("DELETE FROM users WHERE user_id = ?", userId);
        }
        resourceIds.clear();
        userIds.clear();
    }
}