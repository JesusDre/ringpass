-- Boletos: uno por lugar. El QR lleva id + código + firma HMAC (sin datos personales).
CREATE TABLE tickets (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    order_id       BIGINT       NOT NULL,
    event_zone_id  BIGINT       NOT NULL,
    seq            INT          NOT NULL,
    code           VARCHAR(24)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    used_at        DATETIME(6),
    used_by        BIGINT,
    created_at     DATETIME(6)  NOT NULL,
    CONSTRAINT pk_tickets PRIMARY KEY (id),
    CONSTRAINT uk_tickets_code UNIQUE (code),
    CONSTRAINT fk_tickets_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_tickets_zone FOREIGN KEY (event_zone_id) REFERENCES event_zones (id),
    CONSTRAINT fk_tickets_used_by FOREIGN KEY (used_by) REFERENCES users (id),
    CONSTRAINT ck_tickets_status CHECK (status IN ('VALID', 'USED', 'CANCELLED'))
);
CREATE INDEX ix_tickets_order ON tickets (order_id);
