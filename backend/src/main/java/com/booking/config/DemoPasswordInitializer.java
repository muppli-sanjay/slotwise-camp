package com.booking.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// DEMO ONLY: gives every user that has no password the demo password from application-local.properties, so the seed users can log in.
@Component
public class DemoPasswordInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final String seedPassword;

    public DemoPasswordInitializer(JdbcTemplate jdbc, PasswordEncoder passwordEncoder,@Value("${app.seed-password:}") String seedPassword) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.seedPassword = seedPassword;
    }

    @Override
    public void run(String... args) {
        if (seedPassword.isBlank()) {
            return;
        }
        List<Integer> ids = jdbc.queryForList(
                "SELECT user_id FROM users WHERE password_hash IS NULL", Integer.class);
        for (int id : ids) {
            jdbc.update("UPDATE users SET password_hash = ? WHERE user_id = ?",
                    passwordEncoder.encode(seedPassword), id);
        }
        if (!ids.isEmpty()) {
            System.out.println("Demo password set for " + ids.size() + " user(s)");
        }
    }
}