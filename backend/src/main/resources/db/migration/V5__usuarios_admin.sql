-- Taquilleros: pertenecen al organizador que los creó.
ALTER TABLE users ADD COLUMN organizer_id BIGINT;
ALTER TABLE users ADD CONSTRAINT fk_users_organizer FOREIGN KEY (organizer_id) REFERENCES users (id);
CREATE INDEX ix_users_organizer ON users (organizer_id);

-- Cuentas creadas con contraseña temporal: deben cambiarla al entrar por primera vez.
ALTER TABLE users ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
