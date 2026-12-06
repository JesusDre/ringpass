package com.ringpass.dto;

import com.ringpass.model.FeeConfig;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** DTOs de cargos por servicio y comisión sobre donaciones. */
public final class FeeDtos {
    private FeeDtos() {}

    public enum Status { CURRENT, SCHEDULED, PAST }

    /**
     * @param validFrom desde cuándo aplica; vacío = desde ahora. No puede quedar en el pasado.
     */
    public record FeeConfigRequest(
            @NotNull(message = "Escribe el porcentaje por boleto")
            @DecimalMin(value = "0", message = "No puede ser negativo")
            @DecimalMax(value = "30", message = "El máximo es 30 %")
            @Digits(integer = 2, fraction = 2, message = "Usa hasta 2 decimales") BigDecimal ticketFeePercent,

            @NotNull(message = "Escribe el cargo fijo por boleto")
            @DecimalMin(value = "0", message = "No puede ser negativo")
            @DecimalMax(value = "200", message = "El máximo es $200")
            @Digits(integer = 3, fraction = 2, message = "Usa hasta 2 decimales") BigDecimal ticketFeeFixed,

            @NotNull(message = "Escribe la comisión sobre donaciones")
            @DecimalMin(value = "0", message = "No puede ser negativo")
            @DecimalMax(value = "20", message = "El máximo es 20 %")
            @Digits(integer = 2, fraction = 2, message = "Usa hasta 2 decimales") BigDecimal donationFeePercent,

            LocalDateTime validFrom,

            @Size(max = 255, message = "Máximo 255 caracteres") String note) {}

    public record FeeConfigDto(Long id, BigDecimal ticketFeePercent, BigDecimal ticketFeeFixed,
                               BigDecimal donationFeePercent, LocalDateTime validFrom, String note,
                               String createdBy, Status status) {
        public static FeeConfigDto of(FeeConfig f, Status status) {
            return new FeeConfigDto(f.getId(), f.getTicketFeePercent(), f.getTicketFeeFixed(),
                    f.getDonationFeePercent(), f.getValidFrom(), f.getNote(),
                    f.getCreatedBy() == null ? "Sistema" : f.getCreatedBy().getFullName(), status);
        }
    }

    /** Vigente + historial completo (programadas primero, luego la vigente y las anteriores). */
    public record FeesOverview(FeeConfigDto current, List<FeeConfigDto> history) {}
}
