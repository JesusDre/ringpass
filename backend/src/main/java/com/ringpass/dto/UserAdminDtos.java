package com.ringpass.dto;

import com.ringpass.model.Role;
import com.ringpass.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

import static com.ringpass.dto.AuthDtos.NAME_REGEX;

/** DTOs para administrar cuentas: SuperAdmin (organizadores) y organizador (taquilleros). */
public final class UserAdminDtos {
    private UserAdminDtos() {}

    /** Alta de organizador o taquillero. La contraseña la genera el sistema. */
    public record NewAccountRequest(
            @NotBlank(message = "Escribe el nombre")
            @Size(min = 2, max = 80, message = "El nombre debe tener entre 2 y 80 caracteres")
            @Pattern(regexp = NAME_REGEX, message = "El nombre solo puede llevar letras")
            String firstName,

            @NotBlank(message = "Escribe los apellidos")
            @Size(min = 2, max = 100, message = "Los apellidos deben tener entre 2 y 100 caracteres")
            @Pattern(regexp = NAME_REGEX, message = "Los apellidos solo pueden llevar letras")
            String lastName,

            @NotBlank(message = "Escribe el correo")
            @Email(message = "Escribe un correo válido")
            @Size(max = 120, message = "El correo es demasiado largo")
            String email,

            @NotBlank(message = "Escribe el teléfono")
            @Pattern(regexp = "^\\d{10}$", message = "El teléfono debe tener 10 dígitos")
            String phone) {}

    public record AccountDto(Long id, String email, String fullName, String phone, Role role, boolean active,
                             boolean mustChangePassword, String organizerName, LocalDateTime createdAt) {
        public static AccountDto of(User u) {
            return new AccountDto(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole(), u.isActive(),
                    u.isMustChangePassword(), u.getOrganizer() == null ? null : u.getOrganizer().getFullName(),
                    u.getCreatedAt());
        }
    }

    /**
     * Cuenta recién creada con su contraseña temporal. Es la ÚNICA vez que se devuelve:
     * no se guarda en texto plano y no se puede volver a consultar.
     */
    public record NewAccountResponse(AccountDto account, String temporaryPassword) {}
}
