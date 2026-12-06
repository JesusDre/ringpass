package com.ringpass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AccessDtos {
    private AccessDtos() {}

    public enum Result { VALID, ALREADY_USED, INVALID }

    public record ValidateRequest(
            @NotNull(message = "Elige el evento") Long eventId,
            @NotBlank(message = "Escanea o escribe el código") @Size(max = 200) String qr) {}

    /** Respuesta para la taquilla: siempre 200 con el resultado y un mensaje claro. */
    public record ValidateResponse(Result result, String message, Long ticketId, String zoneName, Integer seq,
                                   Integer ofTotal, LocalDateTime usedAt) {
        public static ValidateResponse invalid(String message) {
            return new ValidateResponse(Result.INVALID, message, null, null, null, null, null);
        }
    }

    public record StaffEvent(Long eventId, String name, LocalDateTime eventDate, String venueName, String salesStatus,
                             long sold, long used) {}
}
