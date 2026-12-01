package com.booking.controller;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        String database = jdbc.queryForObject("SELECT current_database()", String.class);
        Integer users = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        return Map.of("status", "UP", "database", database, "users", users);
    }
}