package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.dto.AuthDtos.AuthResponse;
import com.ringpass.dto.AuthDtos.LoginRequest;
import com.ringpass.dto.AuthDtos.RegisterRequest;
import com.ringpass.dto.AuthDtos.UserDto;
import com.ringpass.model.Role;
import com.ringpass.model.User;
import com.ringpass.repository.UserRepository;
import com.ringpass.security.JwtService;
import com.ringpass.security.LoginAttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    static final String BAD_CREDENTIALS = "Correo o contraseña incorrectos.";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginAttemptService attempts;

    /** Registro de aficionados. Deja la sesión iniciada para no pedir un paso extra. */
    @Transactional
    public AuthResponse register(RegisterRequest r) {
        String email = normalize(r.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo.");
        }
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));
        u.setFirstName(r.firstName().trim());
        u.setLastName(r.lastName().trim());
        u.setPhone(r.phone().trim());
        u.setRole(Role.FAN);
        try {
            users.saveAndFlush(u);
        } catch (DataIntegrityViolationException e) {
            // Dos registros simultáneos con el mismo correo
            throw ApiException.conflict("Ya existe una cuenta con ese correo.");
        }
        return respond(u);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        String email = normalize(r.email());
        attempts.lockedFor(email).ifPresent(left -> {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Intenta de nuevo en " + minutes(left) + ".");
        });

        User u = users.findByEmail(email).orElse(null);
        if (u == null || !encoder.matches(r.password(), u.getPasswordHash())) {
            attempts.failed(email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS);
        }
        // Solo se revela que la cuenta está desactivada a quien conoce la contraseña.
        if (!u.isActive()) {
            throw ApiException.forbidden("Tu cuenta está desactivada. Contacta al administrador.");
        }
        attempts.succeeded(email);
        return respond(u);
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        return users.findById(userId).map(UserDto::of)
                .orElseThrow(() -> ApiException.notFound("Usuario no encontrado."));
    }

    private AuthResponse respond(User u) {
        JwtService.Token t = jwt.issue(u);
        return new AuthResponse(t.value(), t.expiresAt(), UserDto.of(u));
    }

    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String minutes(Duration d) {
        long m = Math.max(1, (d.toSeconds() + 59) / 60);
        return m == 1 ? "1 minuto" : m + " minutos";
    }
}
