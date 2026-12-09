-- SOLO PRUEBAS (H2): en MySQL estas son vistas sobre la base de RingMatch (scripts/vistas-ringmatch.sh).
-- Tienen las mismas columnas que las vistas para que Hibernate valide igual que en producción.
CREATE TABLE rm_gyms (id BIGINT PRIMARY KEY, name VARCHAR(120) NOT NULL);
CREATE TABLE rm_weight_categories (id BIGINT PRIMARY KEY, name VARCHAR(60) NOT NULL);
CREATE TABLE rm_events (
    id BIGINT PRIMARY KEY, name VARCHAR(150) NOT NULL, description VARCHAR(2000),
    event_date TIMESTAMP(6) NOT NULL, venue VARCHAR(200) NOT NULL, status VARCHAR(20) NOT NULL
);
CREATE TABLE rm_boxers (
    id BIGINT PRIMARY KEY, first_name VARCHAR(80) NOT NULL, last_name VARCHAR(100) NOT NULL,
    gym_id BIGINT, weight_category_id BIGINT, active BOOLEAN NOT NULL
);
CREATE TABLE rm_bouts (
    id BIGINT PRIMARY KEY, event_id BIGINT NOT NULL, red_corner_id BIGINT NOT NULL, blue_corner_id BIGINT NOT NULL,
    weight_category_id BIGINT, bout_order INT NOT NULL, rounds INT NOT NULL
);
