package com.ringpass.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class HoldDtos {
    private HoldDtos() {}

    public record HoldRequest(
            @NotNull(message = "Elige la zona") Long zoneId,
            @NotNull(message = "Elige cuántos boletos")
            @Min(value = 1, message = "Al menos 1 boleto")
            @Max(value = 10, message = "Máximo 10 boletos") Integer quantity) {}

    /** Apartado con el desglose de lo que se pagaría ahora. */
    public record HoldDto(Long id, Long eventId, String eventName, LocalDateTime eventDate, String venueName,
                          String zoneName, int quantity, BigDecimal unitPrice, BigDecimal subtotal,
                          BigDecimal serviceFee, BigDecimal total, String status, LocalDateTime expiresAt,
                          long secondsLeft) {}
}
