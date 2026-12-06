package com.ringpass.dto;

import com.ringpass.model.PaymentMethod;
import com.ringpass.model.Venue;
import com.ringpass.model.ZoneType;
import jakarta.validation.constraints.*;

/** DTOs de los catálogos del SuperAdmin. Las reglas coinciden con las de Zod en el frontend. */
public final class CatalogDtos {
    private CatalogDtos() {}

    public record ActiveRequest(@NotNull(message = "Indica si está activo") Boolean active) {}

    // ---------- Recintos ----------
    public record VenueRequest(
            @NotBlank(message = "Escribe el nombre del recinto")
            @Size(max = 120, message = "Máximo 120 caracteres") String name,
            @NotBlank(message = "Escribe la dirección")
            @Size(max = 200, message = "Máximo 200 caracteres") String address,
            @NotBlank(message = "Escribe el municipio o ciudad")
            @Size(max = 100, message = "Máximo 100 caracteres") String city,
            @NotBlank(message = "Escribe el estado")
            @Size(max = 60, message = "Máximo 60 caracteres") String state,
            @NotNull(message = "Escribe el aforo máximo")
            @Min(value = 1, message = "El aforo debe ser al menos 1")
            @Max(value = 100000, message = "El aforo no puede pasar de 100,000") Integer maxCapacity) {}

    public record VenueDto(Long id, String name, String address, String city, String state, int maxCapacity,
                           boolean active) {
        public static VenueDto of(Venue v) {
            return new VenueDto(v.getId(), v.getName(), v.getAddress(), v.getCity(), v.getState(),
                    v.getMaxCapacity(), v.isActive());
        }
    }

    // ---------- Tipos de zona ----------
    public record ZoneTypeRequest(
            @NotBlank(message = "Escribe el nombre de la zona")
            @Size(max = 60, message = "Máximo 60 caracteres") String name,
            @Size(max = 255, message = "Máximo 255 caracteres") String description,
            @NotNull(message = "Escribe el orden")
            @Min(value = 1, message = "El orden empieza en 1")
            @Max(value = 99, message = "El orden máximo es 99") Integer sortOrder) {}

    public record ZoneTypeDto(Long id, String name, String description, int sortOrder, boolean active) {
        public static ZoneTypeDto of(ZoneType z) {
            return new ZoneTypeDto(z.getId(), z.getName(), z.getDescription(), z.getSortOrder(), z.isActive());
        }
    }

    // ---------- Métodos de pago ----------
    /** El código solo se usa al crear; después no se puede cambiar. */
    public record PaymentMethodRequest(
            @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,29}$",
                    message = "Usa de 3 a 30 mayúsculas, números o guion bajo (ej. CARD_SANDBOX)") String code,
            @NotBlank(message = "Escribe el nombre")
            @Size(max = 80, message = "Máximo 80 caracteres") String name,
            @Size(max = 255, message = "Máximo 255 caracteres") String description) {}

    public record PaymentMethodDto(Long id, String code, String name, String description, boolean active) {
        public static PaymentMethodDto of(PaymentMethod p) {
            return new PaymentMethodDto(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.isActive());
        }
    }
}
