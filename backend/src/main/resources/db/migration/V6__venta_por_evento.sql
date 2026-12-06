-- Venta de boletos de un evento de RingMatch. event_id es una referencia lógica a rm_events
-- (otra base): sin llave foránea física para no bloquear operaciones de RingMatch.
CREATE TABLE event_sales (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    event_id       BIGINT       NOT NULL,
    organizer_id   BIGINT       NOT NULL,
    venue_id       BIGINT       NOT NULL,
    sales_status   VARCHAR(20)  NOT NULL,
    sales_start    DATETIME(6),
    sales_end      DATETIME(6),
    max_per_order  INT          NOT NULL DEFAULT 6,
    cancelled_at   DATETIME(6),
    version        BIGINT       NOT NULL DEFAULT 0,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    CONSTRAINT pk_event_sales PRIMARY KEY (id),
    CONSTRAINT uk_event_sales_event UNIQUE (event_id),
    CONSTRAINT fk_event_sales_organizer FOREIGN KEY (organizer_id) REFERENCES users (id),
    CONSTRAINT fk_event_sales_venue FOREIGN KEY (venue_id) REFERENCES venues (id),
    CONSTRAINT ck_event_sales_status CHECK (sales_status IN ('DRAFT', 'ON_SALE', 'PAUSED', 'CLOSED', 'CANCELLED')),
    CONSTRAINT ck_event_sales_max CHECK (max_per_order BETWEEN 1 AND 10)
);

CREATE INDEX ix_event_sales_organizer ON event_sales (organizer_id);
CREATE INDEX ix_event_sales_status ON event_sales (sales_status);
