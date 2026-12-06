-- Versión de sesión: se incrementa al cambiar la contraseña para invalidar los tokens anteriores.
ALTER TABLE users ADD COLUMN token_version INT NOT NULL DEFAULT 0;
