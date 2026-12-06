-- Pagos (pasarela sandbox: sin cobros reales; de la tarjeta solo se guardan marca y últimos 4).
CREATE TABLE payments (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    idempotency_key  VARCHAR(64)   NOT NULL,
    user_id          BIGINT        NOT NULL,
    method_id        BIGINT        NOT NULL,
    amount           DECIMAL(10,2) NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    last4            VARCHAR(4),
    brand            VARCHAR(20),
    provider_ref     VARCHAR(40)   NOT NULL,
    decline_reason   VARCHAR(255),
    created_at       DATETIME(6)   NOT NULL,
    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uk_payments_idempotency UNIQUE (idempotency_key),
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_payments_method FOREIGN KEY (method_id) REFERENCES payment_methods (id),
    CONSTRAINT ck_payments_status CHECK (status IN ('APPROVED', 'DECLINED', 'REFUNDED'))
);

-- Órdenes de boletos. hold_id único: un apartado solo se puede pagar una vez.
CREATE TABLE orders (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    user_id         BIGINT        NOT NULL,
    event_sales_id  BIGINT        NOT NULL,
    event_zone_id   BIGINT        NOT NULL,
    hold_id         BIGINT        NOT NULL,
    quantity        INT           NOT NULL,
    unit_price      DECIMAL(10,2) NOT NULL,
    subtotal        DECIMAL(10,2) NOT NULL,
    service_fee     DECIMAL(10,2) NOT NULL,
    total           DECIMAL(10,2) NOT NULL,
    fee_config_id   BIGINT        NOT NULL,
    payment_id      BIGINT        NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT uk_orders_hold UNIQUE (hold_id),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_orders_sales FOREIGN KEY (event_sales_id) REFERENCES event_sales (id),
    CONSTRAINT fk_orders_zone FOREIGN KEY (event_zone_id) REFERENCES event_zones (id),
    CONSTRAINT fk_orders_hold FOREIGN KEY (hold_id) REFERENCES holds (id),
    CONSTRAINT fk_orders_fee FOREIGN KEY (fee_config_id) REFERENCES fee_configs (id),
    CONSTRAINT fk_orders_payment FOREIGN KEY (payment_id) REFERENCES payments (id),
    CONSTRAINT ck_orders_status CHECK (status IN ('PAID', 'REFUNDED'))
);
CREATE INDEX ix_orders_user ON orders (user_id, created_at);
CREATE INDEX ix_orders_sales ON orders (event_sales_id);
