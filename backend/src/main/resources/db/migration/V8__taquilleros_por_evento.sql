-- Taquilleros asignados a cada evento (solo ellos validan sus boletos).
CREATE TABLE event_staff (
    event_sales_id BIGINT NOT NULL,
    staff_id       BIGINT NOT NULL,
    CONSTRAINT pk_event_staff PRIMARY KEY (event_sales_id, staff_id),
    CONSTRAINT fk_event_staff_sales FOREIGN KEY (event_sales_id) REFERENCES event_sales (id),
    CONSTRAINT fk_event_staff_user FOREIGN KEY (staff_id) REFERENCES users (id)
);
