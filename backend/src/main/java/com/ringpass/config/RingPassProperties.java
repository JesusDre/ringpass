package com.ringpass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuración propia de RingPass (prefijo "ringpass" en application.yml). */
@ConfigurationProperties(prefix = "ringpass")
public record RingPassProperties(Jwt jwt, Qr qr, Admin admin, Login login, boolean seedDemo, Integer holdMinutes) {

    public int holdMinutesOrDefault() {
        return holdMinutes == null || holdMinutes <= 0 ? 10 : holdMinutes;
    }

    public record Jwt(String secret, int expirationHours) {}

    public record Qr(String secret) {}

    public record Admin(String email, String password) {}

    /** Bloqueo temporal por intentos fallidos de inicio de sesión. */
    public record Login(int maxAttempts, int lockMinutes) {}
}
