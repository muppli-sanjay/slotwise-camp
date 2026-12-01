package com.booking.repository;

import com.booking.model.Resource;
import com.booking.model.ResourceType;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ResourceRepository {

    private static final String SELECT_COLUMNS =
            "SELECT resource_id, name, type, capacity, active FROM resources ";

    private static final RowMapper<Resource> ROW_MAPPER = (rs, rowNum) -> new Resource(
            rs.getInt("resource_id"),
            rs.getString("name"),
            ResourceType.valueOf(rs.getString("type")),
            rs.getInt("capacity"),
            rs.getBoolean("active"));

    private final JdbcTemplate jdbc;

    public ResourceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Resource insert(Resource resource) {
        Integer id = jdbc.queryForObject(
                "INSERT INTO resources (name, type, capacity, active) VALUES (?, ?, ?, ?) "
              + "RETURNING resource_id",
                Integer.class,
                resource.name(), resource.type().name(), resource.capacity(), resource.active());
        return new Resource(id, resource.name(), resource.type(),resource.capacity(), resource.active());
    }

    public Optional<Resource> findById(int resourceId) {
        return jdbc.query(SELECT_COLUMNS + "WHERE resource_id = ?", ROW_MAPPER, resourceId).stream().findFirst();
    }

    public List<Resource> findAll() {
        return jdbc.query(SELECT_COLUMNS + "ORDER BY resource_id", ROW_MAPPER);
    }

    public List<Resource> findAllActive() {
        return jdbc.query(SELECT_COLUMNS + "WHERE active = TRUE ORDER BY resource_id", ROW_MAPPER);
    }

    // Returns true if a row was updated, false if the id does not exist
    public boolean setActive(int resourceId, boolean active) {
        return jdbc.update("UPDATE resources SET active = ? WHERE resource_id = ?", active, resourceId) > 0;
    }
}