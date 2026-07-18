package com.ecommerce.app.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        try {
            jdbcTemplate.execute("ALTER TABLE users ALTER COLUMN mobile_number TYPE varchar(15)");
        } catch (DataAccessException ignored) {
            // Ignore if the column is already compatible or the table is unavailable.
        }
    }
}
