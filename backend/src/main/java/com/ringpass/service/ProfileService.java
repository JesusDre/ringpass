package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.dto.AuthDtos.AuthResponse;
import com.ringpass.dto.AuthDtos.PasswordChangeRequest;
import com.ringpass.dto.AuthDtos.ProfileRequest;
import com.ringpass.dto.AuthDtos.UserDto;
import com.ringpass.model.User;
import com.ringpass.repository.UserRepository;
import com.ringpass.security.JwtService;
import com.ringpass.security.LoginAttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Perfil del usuario de la sesión: datos personales y cambio de contraseña. */
@Service
@RequiredArgsConstructor
public class ProfileService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginAttemptService attempts;

    /** El correo no se edita aquí: es el usuario de acceso y la referencia de sus compras. */
    @Transactional
    public UserDto update(Long userId, ProfileRequest r) {
        User u = load(userId);
        u.setFirstName(r.firstName().trim());
        u.setLastName(r.lastName().trim());
        u.setPhone(r.phone().trim());
        return UserDto.of(u);
    }

    /**
     * Cambia la contraseña verificando la actual. Incrementa la versión de sesión, así que los tokens
     * anteriores (otros dispositivos) dejan de servir; devuelve un token nuevo para este dispositivo.
     */
    @Transactional
    public AuthResponse changePassword(Long userId, PasswordChangeRequest r) {
        User u = load(userId);
        String key = "password:" + u.getId();
        attempts.lockedFor(key).ifPresent(left -> {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos con la contraseña actual. Espera unos minutos.");
        });
        if (!encoder.matches(r.currentPassword(), u.getPasswordHash())) {
            attempts.failed(key);
            throw new FieldException("currentPassword", "La contraseña actual no es correcta.");
        }
        attempts.succeeded(key);
        if (encoder.matches(r.newPassword(), u.getPasswordHash())) {
            throw new FieldException("newPassword", "La nueva contraseña debe ser distinta a la actual.");
        }
        u.setPasswordHash(encoder.encode(r.newPassword()));
        u.setTokenVersion(u.getTokenVersion() + 1);
        u.setMustChangePassword(false);
        users.saveAndFlush(u);

        JwtService.Token t = jwt.issue(u);
        return new AuthResponse(t.value(), t.expiresAt(), UserDto.of(u));
    }

    private User load(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Usuario no encontrado."));
    }
}
