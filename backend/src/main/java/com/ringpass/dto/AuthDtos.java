package com.ringpass.dto;

import com.ringpass.model.Role;
import com.ringpass.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** DTOs de autenticación. Las reglas coinciden con las de Zod en el frontend. */
public final class AuthDtos {
    private AuthDtos() {}

    public static final String NAME_REGEX = "^[\\p{L}][\\p{L} .'-]*$";
    public static final String PASSWORD_REGEX =
            "^(?=.*[a-záéíóúñ])(?=.*[A-ZÁÉÍÓÚÑ])(?=.*\\d)(?=.*[^\\p{L}\\d\\s]).{8,72}$";
    public static final String PASSWORD_MESSAGE =
            "Usa de 8 a 72 caracteres con una mayúscula, una minúscula, un número y un símbolo.";

    public record RegisterRequest(
            @NotBlank(message = "Escribe tu nombre")
            @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
            @Pattern(regexp = NAME_REGEX, message = "El nombre solo puede llevar letras")
            String firstName,

            @NotBlank(message = "Escribe tus apellidos")
            @Size(min = 2, max = 100, message = "Los apellidos deben tener entre 2 y 100 caracteres")
            @Pattern(regexp = NAME_REGEX, message = "Los apellidos solo pueden llevar letras")
            String lastName,

            @NotBlank(message = "Escribe tu correo")
            @Email(message = "Escribe un correo válido")
            @Size(max = 120, message = "El correo es demasiado largo")
            String email,

            @NotBlank(message = "Escribe tu teléfono")
            @Pattern(regexp = "^\\d{10}$", message = "El teléfono debe tener 10 dígitos")
            String phone,

            @NotBlank(message = "Escribe una contraseña")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE)
            String password) {}

    public record LoginRequest(
            @NotBlank(message = "Escribe tu correo") String email,
            @NotBlank(message = "Escribe tu contraseña") String password) {}

    public record ProfileRequest(
            @NotBlank(message = "Escribe tu nombre")
            @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
            @Pattern(regexp = NAME_REGEX, message = "El nombre solo puede llevar letras")
            String firstName,

            @NotBlank(message = "Escribe tus apellidos")
            @Size(min = 2, max = 100, message = "Los apellidos deben tener entre 2 y 100 caracteres")
            @Pattern(regexp = NAME_REGEX, message = "Los apellidos solo pueden llevar letras")
            String lastName,

            @NotBlank(message = "Escribe tu teléfono")
            @Pattern(regexp = "^\\d{10}$", message = "El teléfono debe tener 10 dígitos")
            String phone) {}

    public record PasswordChangeRequest(
            @NotBlank(message = "Escribe tu contraseña actual") String currentPassword,
            @NotBlank(message = "Escribe la nueva contraseña")
            @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE)
            String newPassword) {}

    public record UserDto(Long id, String email, String firstName, String lastName, String fullName,
                          String phone, Role role, boolean mustChangePassword) {
        public static UserDto of(User u) {
            return new UserDto(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getFullName(),
                    u.getPhone(), u.getRole(), u.isMustChangePassword());
        }
    }

    public record AuthResponse(String token, Instant expiresAt, UserDto user) {}
}
