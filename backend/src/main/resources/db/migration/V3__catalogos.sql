-- Catálogos que administra el SuperAdmin.

CREATE TABLE venues (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(120) NOT NULL,
    address       VARCHAR(200) NOT NULL,
    city          VARCHAR(100) NOT NULL,
    state         VARCHAR(60)  NOT NULL,
    max_capacity  INT          NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT pk_venues PRIMARY KEY (id),
    CONSTRAINT uk_venues_name_city UNIQUE (name, city),
    CONSTRAINT ck_venues_capacity CHECK (max_capacity BETWEEN 1 AND 100000)
);

CREATE TABLE zone_types (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(60)  NOT NULL,
    description   VARCHAR(255),
    sort_order    INT          NOT NULL DEFAULT 0,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT pk_zone_types PRIMARY KEY (id),
    CONSTRAINT uk_zone_types_name UNIQUE (name)
);

CREATE TABLE payment_methods (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    code          VARCHAR(30)  NOT NULL,
    name          VARCHAR(80)  NOT NULL,
    description   VARCHAR(255),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT pk_payment_methods PRIMARY KEY (id),
    CONSTRAINT uk_payment_methods_code UNIQUE (code),
    CONSTRAINT uk_payment_methods_name UNIQUE (name)
);

-- Valores iniciales para que la app funcione desde el primer despliegue.
INSERT INTO zone_types (name, description, sort_order, active, created_at, updated_at) VALUES
  ('Ring side',  'Primera fila alrededor del ring',     1, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('Preferente', 'Filas cercanas con buena visibilidad', 2, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('General',    'Admisión general',                     3, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO payment_methods (code, name, description, active, created_at, updated_at) VALUES
  ('CARD_SANDBOX', 'Tarjeta (sandbox)', 'Pago con tarjeta de prueba, sin cobros reales', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('TRANSFER_SIM', 'Transferencia simulada', 'Transferencia bancaria simulada', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  ('CASH_BOX', 'Efectivo en taquilla', 'Pago en efectivo el día del evento', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
