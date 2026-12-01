package com.booking.repository;

import com.booking.model.Role;
import com.booking.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    // A user together with the stored BCrypt hash. Used only for login.
    public record UserCredentials(User user, String passwordHash) { }

    private static final String SELECT_COLUMNS = "SELECT user_id, name, email, role FROM users ";

    private static final RowMapper<User> ROW_MAPPER = (rs, rowNum) -> new User(
            rs.getInt("user_id"),
            rs.getString("name"),
            rs.getString("email"),
            Role.valueOf(rs.getString("role")));

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // A user with no password. Such a user cannot log in.
    public User insert(User user) {
        return insert(user, null);
    }

    public User insert(User user, String passwordHash) {
        Integer id = jdbc.queryForObject(
                "INSERT INTO users (name, email, role, password_hash) "
              + "VALUES (?, ?, ?, ?::varchar) RETURNING user_id",
                Integer.class,
                user.name(), user.email(), user.role().name(), passwordHash);
        return new User(id, user.name(), user.email(), user.role());
    }
    // Returns false when the user does not exist
    public boolean updatePasswordHash(int userId, String passwordHash) {
        return jdbc.update("UPDATE users SET password_hash = ? WHERE user_id = ?",passwordHash, userId) > 0;
    }
    public Optional<User> findById(int userId) {
        return jdbc.query(SELECT_COLUMNS + "WHERE user_id = ?", ROW_MAPPER, userId).stream().findFirst();
    }

    public Optional<User> findByEmail(String email) {
        return jdbc.query(SELECT_COLUMNS + "WHERE email = ?", ROW_MAPPER, email).stream().findFirst();
    }

    public Optional<UserCredentials> findCredentialsByEmail(String email) {
        return jdbc.query(
                "SELECT user_id, name, email, role, password_hash FROM users WHERE email = ?",
                (rs, n) -> new UserCredentials(ROW_MAPPER.mapRow(rs, n),rs.getString("password_hash")),
                email).stream().findFirst();
    }

    public List<User> findAll() {
        return jdbc.query(SELECT_COLUMNS + "ORDER BY user_id", ROW_MAPPER);
    }
}