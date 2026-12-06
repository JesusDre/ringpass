-- Zonas de un evento (precio y aforo). Las configura el organizador (#15).
-- sold aumenta al confirmarse una compra; los apartados temporales se restan aparte (#16).
CREATE TABLE event_zones (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    event_sales_id  BIGINT        NOT NULL,
    zone_type_id    BIGINT        NOT NULL,
    price           DECIMAL(10,2) NOT NULL,
    capacity        INT           NOT NULL,
    sold            INT           NOT NULL DEFAULT 0,
    version         BIGINT        NOT NULL DEFAULT 0,
    created_at      DATETIME(6)   NOT NULL,
    updated_at      DATETIME(6)   NOT NULL,
    CONSTRAINT pk_event_zones PRIMARY KEY (id),
    CONSTRAINT uk_event_zones_type UNIQUE (event_sales_id, zone_type_id),
    CONSTRAINT fk_event_zones_sales FOREIGN KEY (event_sales_id) REFERENCES event_sales (id),
    CONSTRAINT fk_event_zones_type FOREIGN KEY (zone_type_id) REFERENCES zone_types (id),
    CONSTRAINT ck_event_zones_price CHECK (price > 0),
    CONSTRAINT ck_event_zones_capacity CHECK (capacity > 0),
    CONSTRAINT ck_event_zones_sold CHECK (sold BETWEEN 0 AND capacity)
);
