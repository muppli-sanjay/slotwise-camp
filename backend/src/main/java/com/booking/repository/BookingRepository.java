package com.booking.repository;

import com.booking.exception.BookingConflictException;
import com.booking.model.Booking;
import com.booking.model.BookingStatus;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class BookingRepository {

    // SQLState raised by the capacity trigger 
    private static final String EXCLUSION_VIOLATION = "23P01";
    private static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Kolkata");

    private static final String INSERT =
            "INSERT INTO bookings (resource_id, user_id, during, seats, status, recurrence_id) "
          + "VALUES (?, ?, tstzrange(?::timestamptz, ?::timestamptz, '[)'), ?, ?, ?::int) "
          + "RETURNING booking_id";

    private static final String SELECT_COLUMNS =
            "SELECT booking_id, resource_id, user_id, "
          + "lower(during) AS start_time, upper(during) AS end_time, "
          + "seats, status, recurrence_id FROM bookings ";

    private static final String CANCEL =
            "UPDATE bookings SET status = 'CANCELLED' "
          + "WHERE booking_id = ? AND status = 'CONFIRMED'";

    private static final String SELECT_OVERLAPPING =
            SELECT_COLUMNS
          + "WHERE resource_id = ? AND status = 'CONFIRMED' "
          + "AND during && tstzrange(?::timestamptz, ?::timestamptz, '[)') "
          + "ORDER BY lower(during)";

    private static final RowMapper<Booking> ROW_MAPPER = (rs, rowNum) -> {
        int recurrence = rs.getInt("recurrence_id");
        Integer recurrenceId = rs.wasNull() ? null : recurrence;
        return new Booking(
                rs.getInt("booking_id"),
                rs.getInt("resource_id"),
                rs.getInt("user_id"),
                rs.getObject("start_time", OffsetDateTime.class)
                        .atZoneSameInstant(CAMPUS_ZONE).toOffsetDateTime(),
                rs.getObject("end_time", OffsetDateTime.class)
                        .atZoneSameInstant(CAMPUS_ZONE).toOffsetDateTime(),
                rs.getInt("seats"),
                BookingStatus.valueOf(rs.getString("status")),
                recurrenceId);
    };

    private final JdbcTemplate jdbc;

    public BookingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Throws BookingConflictException (with a generic message) when PostgreSQL rejects the booking. The service adds the resource name and seat details.
    public Booking insert(Booking booking) {
        try {
            Integer id = jdbc.queryForObject(INSERT, Integer.class,
                    booking.resourceId(), booking.userId(),
                    booking.startTime(), booking.endTime(),
                    booking.seats(), booking.status().name(), booking.recurrenceId());
            return new Booking(id, booking.resourceId(), booking.userId(),
                    booking.startTime(), booking.endTime(), booking.seats(),
                    booking.status(), booking.recurrenceId());

        } catch (DataAccessException e) {
            if (isExclusionViolation(e)) {
                throw new BookingConflictException("Not enough free seats", e);
            }
            throw e;
        }
    }

    public Optional<Booking> findById(int bookingId) {
        return jdbc.query(SELECT_COLUMNS + "WHERE booking_id = ?", ROW_MAPPER, bookingId).stream().findFirst();
    }

    public List<Booking> findAll() {
        return jdbc.query(SELECT_COLUMNS + "ORDER BY booking_id", ROW_MAPPER);
    }

    public List<Booking> findByResource(int resourceId) {
        return jdbc.query(SELECT_COLUMNS + "WHERE resource_id = ? ORDER BY lower(during)",ROW_MAPPER, resourceId);
    }

    // Soft cancel. Returns true if a CONFIRMED booking was cancelled, false otherwise.
    public boolean cancel(int bookingId) {
        return jdbc.update(CANCEL, bookingId) > 0;
    }

    public List<Booking> findConfirmedOverlapping(int resourceId, OffsetDateTime from,OffsetDateTime to) {
        return jdbc.query(SELECT_OVERLAPPING, ROW_MAPPER, resourceId, from, to);
    }

    // Booking requests a user MADE in [from, to). A recurring series counts as one. Cancelled bookings count too, so book-cancel-book loops cannot beat the limit.
    public int countCreatedBetween(int userId, OffsetDateTime from, OffsetDateTime to) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT COALESCE('r' || recurrence_id, 'b' || booking_id)) "
              + "FROM bookings WHERE user_id = ? "
              + "AND created_at >= ?::timestamptz AND created_at < ?::timestamptz",
                Integer.class, userId, from, to);
        return n == null ? 0 : n;
    }

    // Highest seat usage inside [from, to), calculated by the database function
    public int peakSeatsUsed(int resourceId, OffsetDateTime from, OffsetDateTime to) {
        Integer peak = jdbc.queryForObject(
                "SELECT peak_seats_used(?, tstzrange(?::timestamptz, ?::timestamptz, '[)'))",
                Integer.class, resourceId, from, to);
        return peak == null ? 0 : peak;
    }

    // Walks down the chain of causes looking for the original PostgreSQL error
    private static boolean isExclusionViolation(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && EXCLUSION_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}