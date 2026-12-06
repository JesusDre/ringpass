package com.ringpass.dto;

import com.ringpass.dto.OrderDtos.CardRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class DonationDtos {
    private DonationDtos() {}

    public record DonationRequest(
            @NotNull(message = "Elige el evento") Long eventId,
            @NotNull(message = "Elige al peleador") Long boxerId,
            @NotNull(message = "Escribe el monto")
            @DecimalMin(value = "20", message = "La donación mínima es de $20")
            @DecimalMax(value = "10000", message = "La donación máxima es de $10,000")
            @Digits(integer = 5, fraction = 2, message = "Usa hasta 2 decimales") BigDecimal amount,
            @Size(max = 200, message = "Máximo 200 caracteres") String message,
            boolean anonymous,
            @NotBlank(message = "Elige el método de pago") String paymentMethod,
            @Valid CardRequest card,
            @NotBlank @Size(max = 64) String idempotencyKey) {}

    public record DonationDto(Long id, Long eventId, Long boxerId, String boxerName, BigDecimal amount,
                              BigDecimal platformFee, BigDecimal netAmount, String message, boolean anonymous,
                              String paymentMethod, String cardLast4, String paymentRef, LocalDateTime createdAt) {}

    public record FighterTotal(Long boxerId, String boxerName, BigDecimal total, long donors, boolean onCard) {}

    public record PublicMessage(String donor, String boxerName, BigDecimal amount, String message, LocalDateTime createdAt) {}

    /** Resumen público de un evento: lo recaudado por peleador y los últimos mensajes. */
    public record EventDonations(List<FighterTotal> fighters, List<PublicMessage> messages) {}

    // ---------- SuperAdmin ----------
    public record BoxerBalance(Long boxerId, String boxerName, long donations, BigDecimal gross, BigDecimal fees,
                               BigDecimal net, BigDecimal paidOut, BigDecimal pending) {}

    public record PayoutRequest(
            @NotNull(message = "Elige al peleador") Long boxerId,
            @NotNull(message = "Escribe el monto")
            @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
            @Digits(integer = 8, fraction = 2, message = "Usa hasta 2 decimales") BigDecimal amount,
            @NotBlank(message = "Escribe la referencia (folio de transferencia, recibo…)")
            @Size(max = 80, message = "Máximo 80 caracteres") String reference,
            @PastOrPresent(message = "La fecha no puede ser futura") LocalDate paidAt) {}

    public record PayoutDto(Long id, Long boxerId, String boxerName, BigDecimal amount, String reference,
                            LocalDate paidAt, String registeredBy) {}
}
