package com.booking.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RecurrenceRepository {

    private final JdbcTemplate jdbc;

    public RecurrenceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int insert(String rule, int occurrences) {
        Integer id = jdbc.queryForObject(
                "INSERT INTO recurrence_groups (rule, occurrences) VALUES (?, ?) "
              + "RETURNING recurrence_id",
                Integer.class, rule, occurrences);
        return id;
    }
}