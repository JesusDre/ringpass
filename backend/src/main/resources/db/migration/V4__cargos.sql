-- Cargos por servicio (boletos) y comisión de plataforma (donaciones).
-- Historial: nunca se edita una configuración; se agrega una nueva con su fecha de inicio.
-- La vigente es la de valid_from más reciente que ya empezó.
CREATE TABLE fee_configs (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    ticket_fee_percent    DECIMAL(5,2)  NOT NULL,
    ticket_fee_fixed      DECIMAL(10,2) NOT NULL,
    donation_fee_percent  DECIMAL(5,2)  NOT NULL,
    valid_from            DATETIME(6)   NOT NULL,
    note                  VARCHAR(255),
    created_by            BIGINT,
    created_at            DATETIME(6)   NOT NULL,
    CONSTRAINT pk_fee_configs PRIMARY KEY (id),
    CONSTRAINT uk_fee_configs_valid_from UNIQUE (valid_from),
    CONSTRAINT fk_fee_configs_user FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT ck_fee_ticket_pct CHECK (ticket_fee_percent BETWEEN 0 AND 30),
    CONSTRAINT ck_fee_ticket_fixed CHECK (ticket_fee_fixed BETWEEN 0 AND 200),
    CONSTRAINT ck_fee_donation_pct CHECK (donation_fee_percent BETWEEN 0 AND 20)
);

-- Configuración inicial: 8 % + $10 por boleto; donaciones sin comisión.
INSERT INTO fee_configs (ticket_fee_percent, ticket_fee_fixed, donation_fee_percent, valid_from, note, created_at)
VALUES (8.00, 10.00, 0.00, '2026-01-01 00:00:00', 'Configuración inicial', CURRENT_TIMESTAMP);
