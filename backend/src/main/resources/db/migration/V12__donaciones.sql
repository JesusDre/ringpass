-- Donaciones del público a peleadores de la cartelera. boxer_id y event_id son referencias
-- lógicas a RingMatch (otra base), sin llave foránea física.
CREATE TABLE donations (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    user_id         BIGINT        NOT NULL,
    boxer_id        BIGINT        NOT NULL,
    boxer_name      VARCHAR(190)  NOT NULL,
    event_id        BIGINT        NOT NULL,
    event_sales_id  BIGINT        NOT NULL,
    amount          DECIMAL(10,2) NOT NULL,
    platform_fee    DECIMAL(10,2) NOT NULL,
    net_amount      DECIMAL(10,2) NOT NULL,
    fee_config_id   BIGINT        NOT NULL,
    message         VARCHAR(200),
    anonymous       BOOLEAN       NOT NULL,
    payment_id      BIGINT        NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    CONSTRAINT pk_donations PRIMARY KEY (id),
    CONSTRAINT fk_donations_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_donations_sales FOREIGN KEY (event_sales_id) REFERENCES event_sales (id),
    CONSTRAINT fk_donations_fee FOREIGN KEY (fee_config_id) REFERENCES fee_configs (id),
    CONSTRAINT fk_donations_payment FOREIGN KEY (payment_id) REFERENCES payments (id),
    CONSTRAINT ck_donations_amount CHECK (amount BETWEEN 20 AND 10000)
);
CREATE INDEX ix_donations_boxer ON donations (boxer_id);
CREATE INDEX ix_donations_event ON donations (event_id, boxer_id);
CREATE INDEX ix_donations_user ON donations (user_id, created_at);

-- Liquidaciones: registro de que lo donado se entregó al peleador.
CREATE TABLE payouts (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    boxer_id       BIGINT        NOT NULL,
    boxer_name     VARCHAR(190)  NOT NULL,
    amount         DECIMAL(10,2) NOT NULL,
    reference      VARCHAR(80)   NOT NULL,
    paid_at        DATE          NOT NULL,
    registered_by  BIGINT        NOT NULL,
    created_at     DATETIME(6)   NOT NULL,
    CONSTRAINT pk_payouts PRIMARY KEY (id),
    CONSTRAINT fk_payouts_user FOREIGN KEY (registered_by) REFERENCES users (id),
    CONSTRAINT ck_payouts_amount CHECK (amount > 0)
);
CREATE INDEX ix_payouts_boxer ON payouts (boxer_id);
