package com.booking.repository;

import com.booking.model.WaitlistEntry;
import com.booking.model.WaitlistStatus;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class WaitlistRepository {

    private static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Kolkata");

    private static final String SELECT_COLUMNS =
            "SELECT waitlist_id, resource_id, user_id, "
          + "lower(during) AS start_time, upper(during) AS end_time, seats, status FROM waitlist ";

    private static final RowMapper<WaitlistEntry> ROW_MAPPER = (rs, rowNum) -> new WaitlistEntry(
            rs.getInt("waitlist_id"),
            rs.getInt("resource_id"),
            rs.getInt("user_id"),
            rs.getObject("start_time", OffsetDateTime.class).atZoneSameInstant(CAMPUS_ZONE).toOffsetDateTime(),
            rs.getObject("end_time", OffsetDateTime.class).atZoneSameInstant(CAMPUS_ZONE).toOffsetDateTime(),
            rs.getInt("seats"),
            WaitlistStatus.valueOf(rs.getString("status")));

    private final JdbcTemplate jdbc;

    public WaitlistRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public WaitlistEntry insert(int resourceId, int userId, OffsetDateTime start,OffsetDateTime end, int seats) {
        Integer id = jdbc.queryForObject(
                "INSERT INTO waitlist (resource_id, user_id, during, seats, status) "
              + "VALUES (?, ?, tstzrange(?::timestamptz, ?::timestamptz, '[)'), ?, 'WAITING') "
              + "RETURNING waitlist_id",
                Integer.class, resourceId, userId, start, end, seats);
        return new WaitlistEntry(id, resourceId, userId, start, end, seats, WaitlistStatus.WAITING);
    }

    public List<WaitlistEntry> findWaiting(int resourceId) {
        return jdbc.query(SELECT_COLUMNS
                + "WHERE resource_id = ? AND status = 'WAITING' "
                + "ORDER BY created_at, waitlist_id", ROW_MAPPER, resourceId);
    }

    // FOR UPDATE SKIP LOCKED: if two cancellations run at the same time, each waitlist row is handled by only one of them
    public List<WaitlistEntry> findWaitingOverlapping(int resourceId, OffsetDateTime from,OffsetDateTime to) {
        return jdbc.query(SELECT_COLUMNS
                + "WHERE resource_id = ? AND status = 'WAITING' "
                + "AND during && tstzrange(?::timestamptz, ?::timestamptz, '[)') "
                + "ORDER BY created_at, waitlist_id "
                + "FOR UPDATE SKIP LOCKED", ROW_MAPPER, resourceId, from, to);
    }

    public void updateStatus(int waitlistId, WaitlistStatus status) {
        jdbc.update("UPDATE waitlist SET status = ? WHERE waitlist_id = ?",status.name(), waitlistId);
    }
}