package com.ringpass.config;

import com.ringpass.model.Role;
import com.ringpass.model.User;
import com.ringpass.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Crea el SuperAdmin con ADMIN_EMAIL y ADMIN_PASSWORD si todavía no existe.
 * Si ya existe no toca su contraseña (se cambia desde su perfil).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {
    private final RingPassProperties props;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var admin = props.admin();
        if (admin == null || admin.password() == null || admin.password().isBlank()) {
            log.warn("ADMIN_PASSWORD vacío: no se creó el SuperAdmin.");
            return;
        }
        String email = admin.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) return;

        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(admin.password()));
        u.setFirstName("Super");
        u.setLastName("Admin");
        u.setRole(Role.SUPERADMIN);
        users.save(u);
        log.info("SuperAdmin creado: {}", email);
    }
}
