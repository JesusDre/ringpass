-- Apartados temporales: reservan lugares mientras el aficionado paga (10 min).
CREATE TABLE holds (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    user_id        BIGINT       NOT NULL,
    event_zone_id  BIGINT       NOT NULL,
    quantity       INT          NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    expires_at     DATETIME(6)  NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    CONSTRAINT pk_holds PRIMARY KEY (id),
    CONSTRAINT fk_holds_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_holds_zone FOREIGN KEY (event_zone_id) REFERENCES event_zones (id),
    CONSTRAINT ck_holds_quantity CHECK (quantity BETWEEN 1 AND 10),
    CONSTRAINT ck_holds_status CHECK (status IN ('ACTIVE', 'CONVERTED', 'EXPIRED', 'RELEASED'))
);
CREATE INDEX ix_holds_zone_active ON holds (event_zone_id, status, expires_at);
CREATE INDEX ix_holds_user ON holds (user_id, status);
