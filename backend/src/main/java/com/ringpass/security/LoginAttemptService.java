package com.ringpass.security;

import com.ringpass.config.RingPassProperties;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bloqueo temporal por correo: con N intentos fallidos dentro de la ventana, el correo queda
 * bloqueado hasta que el más antiguo salga de la ventana. Se guarda en memoria (una instancia
 * del backend por ambiente), así que un reinicio limpia los contadores.
 */
@Service
public class LoginAttemptService {
    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public LoginAttemptService(RingPassProperties props, Clock clock) {
        var login = props.login();
        this.maxAttempts = login == null || login.maxAttempts() <= 0 ? 5 : login.maxAttempts();
        this.window = Duration.ofMinutes(login == null || login.lockMinutes() <= 0 ? 15 : login.lockMinutes());
        this.clock = clock;
    }

    /** Si el correo está bloqueado, cuánto falta para que se libere. */
    public Optional<Duration> lockedFor(String email) {
        Deque<Instant> q = failures.get(email);
        if (q == null) return Optional.empty();
        synchronized (q) {
            prune(q);
            if (q.size() < maxAttempts) return Optional.empty();
            return Optional.of(Duration.between(clock.instant(), q.peekFirst().plus(window)));
        }
    }

    public void failed(String email) {
        Deque<Instant> q = failures.computeIfAbsent(email, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q);
            q.addLast(clock.instant());
            while (q.size() > maxAttempts) q.pollFirst();
        }
    }

    public void succeeded(String email) {
        failures.remove(email);
    }

    private void prune(Deque<Instant> q) {
        Instant limit = clock.instant().minus(window);
        while (!q.isEmpty() && !q.peekFirst().isAfter(limit)) q.pollFirst();
    }
}
