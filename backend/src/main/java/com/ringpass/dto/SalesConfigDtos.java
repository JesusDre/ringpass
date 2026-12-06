package com.ringpass.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Configuración de la venta de un evento por su organizador. */
public final class SalesConfigDtos {
    private SalesConfigDtos() {}

    public record ZoneRequest(
            @NotNull(message = "Elige el tipo de zona") Long zoneTypeId,
            @NotNull(message = "Escribe el precio")
            @DecimalMin(value = "1", message = "El precio mínimo es $1")
            @DecimalMax(value = "100000", message = "El precio máximo es $100,000")
            @Digits(integer = 6, fraction = 2, message = "Usa hasta 2 decimales") BigDecimal price,
            @NotNull(message = "Escribe el aforo")
            @Min(value = 1, message = "Al menos 1 lugar") Integer capacity) {}

    public record ZonesRequest(@NotNull @Size(max = 20, message = "Máximo 20 zonas") List<@Valid ZoneRequest> zones) {}

    public record SettingsRequest(
            LocalDateTime salesStart,
            @NotNull(message = "Indica cuándo termina la venta") LocalDateTime salesEnd,
            @NotNull(message = "Indica el máximo por compra")
            @Min(value = 1, message = "Mínimo 1 boleto") @Max(value = 10, message = "Máximo 10 boletos") Integer maxPerOrder) {}

    public enum Action { PUBLISH, PAUSE, RESUME }

    public record StatusRequest(@NotNull(message = "Indica la acción") Action action) {}

    public record StaffRequest(@NotNull List<Long> staffIds) {}

    public record ZoneDto(Long id, Long zoneTypeId, String name, BigDecimal price, int capacity, int sold) {}

    public record StaffOption(Long id, String fullName, String email, boolean active, boolean assigned) {}

    public record ZoneTypeOption(Long id, String name, String description) {}

    /** Todo lo que el organizador necesita para configurar la venta. */
    public record SalesConfig(Long eventId, String eventName, LocalDateTime eventDate, String status,
                              String venueName, int venueCapacity, LocalDateTime salesStart, LocalDateTime salesEnd,
                              int maxPerOrder, List<ZoneDto> zones, List<StaffOption> staff,
                              List<String> missingToPublish) {}
}
