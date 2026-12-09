package com.ringpass.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

/** Inserta datos de RingMatch en las tablas rm_* de prueba (en MySQL son vistas de solo lectura). */
public class RingMatchFixture {
    private static final AtomicLong IDS = new AtomicLong(10_000);
    private final JdbcTemplate jdbc;

    public RingMatchFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long event(String name, LocalDateTime date, String status) {
        long id = IDS.incrementAndGet();
        jdbc.update("INSERT INTO rm_events (id, name, description, event_date, venue, status) VALUES (?,?,?,?,?,?)",
                id, name, "Función de prueba", date, "Auditorio de prueba", status);
        return id;
    }

    public void setStatus(long eventId, String status) {
        jdbc.update("UPDATE rm_events SET status = ? WHERE id = ?", status, eventId);
    }

    public long boxer(String first, String last) {
        long id = IDS.incrementAndGet();
        jdbc.update("MERGE INTO rm_gyms KEY (id) VALUES (1, 'Gimnasio Zapata')");
        jdbc.update("MERGE INTO rm_weight_categories KEY (id) VALUES (1, 'Ligero')");
        jdbc.update("INSERT INTO rm_boxers (id, first_name, last_name, gym_id, weight_category_id, active) VALUES (?,?,?,?,?,?)",
                id, first, last, 1, 1, true);
        return id;
    }

    public long bout(long eventId, long red, long blue, int order) {
        long id = IDS.incrementAndGet();
        jdbc.update("INSERT INTO rm_bouts (id, event_id, red_corner_id, blue_corner_id, weight_category_id, bout_order, rounds) "
                + "VALUES (?,?,?,?,?,?,?)", id, eventId, red, blue, 1, order, 3);
        return id;
    }
}
