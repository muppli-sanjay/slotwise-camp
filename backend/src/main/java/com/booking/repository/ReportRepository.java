package com.booking.repository;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReportRepository {

    public record UtilizationRow(int resourceId, String resourceName, double bookedHours,int openHours, double utilizationPct, int rank) { }

    public record PeakHourRow(int hourOfDay, int bookings, int rank) { }

    public record TopUserRow(int userId, String name, int bookings, double hours,double sharePct, int rank) { }

    public record CancellationRow(int resourceId, String resourceName, int total, int cancelled,double ratePct, double overallRatePct) { }

    private static final String UTILIZATION =
            "WITH params AS ( "
          + "  SELECT tstzrange(?::timestamptz, ?::timestamptz, '[)') AS win, "
          + "         ?::numeric AS open_hours "
          + "), booked AS ( "
          + "  SELECT b.resource_id, "
          + "         SUM(EXTRACT(EPOCH FROM (upper(b.during * p.win) - lower(b.during * p.win))) "
          + "             / 3600.0 * b.seats / r2.capacity) AS booked_hours "
          + "  FROM bookings b JOIN resources r2 ON r2.resource_id = b.resource_id "
          + "  CROSS JOIN params p "
          + "  WHERE b.status = 'CONFIRMED' AND b.during && p.win "
          + "  GROUP BY b.resource_id "
          + ") "
          + "SELECT r.resource_id, r.name, "
          + "       ROUND(COALESCE(bk.booked_hours, 0), 2) AS booked_hours, "
          + "       p.open_hours, "
          + "       ROUND(COALESCE(bk.booked_hours, 0) * 100.0 / p.open_hours, 1) AS utilization_pct, "
          + "       RANK() OVER (ORDER BY COALESCE(bk.booked_hours, 0) DESC) AS rnk "
          + "FROM resources r CROSS JOIN params p "
          + "LEFT JOIN booked bk ON bk.resource_id = r.resource_id "
          + "WHERE r.active = TRUE "
          + "ORDER BY rnk, r.resource_id";

    private static final String PEAK_HOURS =
            "WITH params AS ( "
          + "  SELECT tstzrange(?::timestamptz, ?::timestamptz, '[)') AS win "
          + "), booked_hours AS ( "
          + "  SELECT EXTRACT(HOUR FROM g AT TIME ZONE 'Asia/Kolkata')::int AS hour_of_day "
          + "  FROM bookings b CROSS JOIN params p "
          + "  CROSS JOIN LATERAL generate_series( "
          + "       date_trunc('hour', lower(b.during), 'Asia/Kolkata'), "
          + "       upper(b.during) - interval '1 second', "
          + "       interval '1 hour') AS g "
          + "  WHERE b.status = 'CONFIRMED' AND b.during && p.win "
          + "), hour_counts AS ( "
          + "  SELECT hour_of_day, COUNT(*) AS bookings "
          + "  FROM booked_hours GROUP BY hour_of_day "
          + ") "
          + "SELECT hour_of_day, bookings, "
          + "       RANK() OVER (ORDER BY bookings DESC) AS rnk "
          + "FROM hour_counts "
          + "ORDER BY rnk, hour_of_day "
          + "LIMIT 5";

    private static final String TOP_USERS =
            "WITH params AS ( "
          + "  SELECT tstzrange(?::timestamptz, ?::timestamptz, '[)') AS win "
          + "), user_stats AS ( "
          + "  SELECT b.user_id, COUNT(*) AS bookings, "
          + "         SUM(EXTRACT(EPOCH FROM (upper(b.during) - lower(b.during))) / 3600.0) AS hours "
          + "  FROM bookings b CROSS JOIN params p "
          + "  WHERE b.status = 'CONFIRMED' AND b.during && p.win "
          + "  GROUP BY b.user_id "
          + ") "
          + "SELECT u.user_id, u.name, us.bookings, ROUND(us.hours, 2) AS hours, "
          + "       ROUND(100.0 * us.bookings / SUM(us.bookings) OVER (), 1) AS share_pct, "
          + "       RANK() OVER (ORDER BY us.bookings DESC) AS rnk "
          + "FROM user_stats us JOIN users u ON u.user_id = us.user_id "
          + "ORDER BY rnk, us.hours DESC, u.user_id "
          + "LIMIT 5";

    private static final String CANCELLATION_RATES =
            "WITH params AS ( "
          + "  SELECT tstzrange(?::timestamptz, ?::timestamptz, '[)') AS win "
          + "), per_resource AS ( "
          + "  SELECT b.resource_id, COUNT(*) AS total, "
          + "         COUNT(*) FILTER (WHERE b.status = 'CANCELLED') AS cancelled "
          + "  FROM bookings b CROSS JOIN params p "
          + "  WHERE b.during && p.win "
          + "  GROUP BY b.resource_id "
          + ") "
          + "SELECT r.resource_id, r.name, pr.total, pr.cancelled, "
          + "       ROUND(100.0 * pr.cancelled / pr.total, 1) AS rate_pct, "
          + "       ROUND(100.0 * SUM(pr.cancelled) OVER () / SUM(pr.total) OVER (), 1) AS overall_pct "
          + "FROM per_resource pr JOIN resources r ON r.resource_id = pr.resource_id "
          + "ORDER BY r.resource_id";

    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<UtilizationRow> utilization(OffsetDateTime from, OffsetDateTime to, int openHours) {
        return jdbc.query(UTILIZATION, (rs, n) -> new UtilizationRow(
                rs.getInt("resource_id"),
                rs.getString("name"),
                rs.getDouble("booked_hours"),
                rs.getInt("open_hours"),
                rs.getDouble("utilization_pct"),
                rs.getInt("rnk")), from, to, openHours);
    }

    public List<PeakHourRow> peakHours(OffsetDateTime from, OffsetDateTime to) {
        return jdbc.query(PEAK_HOURS, (rs, n) -> new PeakHourRow(
                rs.getInt("hour_of_day"),
                rs.getInt("bookings"),
                rs.getInt("rnk")), from, to);
    }

    public List<TopUserRow> topUsers(OffsetDateTime from, OffsetDateTime to) {
        return jdbc.query(TOP_USERS, (rs, n) -> new TopUserRow(
                rs.getInt("user_id"),
                rs.getString("name"),
                rs.getInt("bookings"),
                rs.getDouble("hours"),
                rs.getDouble("share_pct"),
                rs.getInt("rnk")), from, to);
    }

    public List<CancellationRow> cancellationRates(OffsetDateTime from, OffsetDateTime to) {
        return jdbc.query(CANCELLATION_RATES, (rs, n) -> new CancellationRow(
                rs.getInt("resource_id"),
                rs.getString("name"),
                rs.getInt("total"),
                rs.getInt("cancelled"),
                rs.getDouble("rate_pct"),
                rs.getDouble("overall_pct")), from, to);
    }
}