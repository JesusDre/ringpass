package com.ringpass.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class OrderDtos {
    private OrderDtos() {}

    public record CardRequest(
            @NotBlank(message = "Escribe el número de tarjeta") @Size(max = 23) String number,
            @NotBlank(message = "Escribe el nombre como aparece en la tarjeta") @Size(max = 80) String holder,
            @Pattern(regexp = "^(0[1-9]|1[0-2])$", message = "Mes inválido") String expMonth,
            @Pattern(regexp = "^\\d{2}$", message = "Año inválido") String expYear,
            @Pattern(regexp = "^\\d{3,4}$", message = "CVV inválido") String cvv) {}

    /**
     * @param idempotencyKey lo genera el cliente por intento: si la petición se repite (doble clic,
     *                       reintento de red) no se cobra dos veces.
     */
    public record CheckoutRequest(
            @NotBlank(message = "Elige el método de pago") String paymentMethod,
            @Valid CardRequest card,
            @NotBlank @Size(max = 64) String idempotencyKey) {}

    public record PaymentMethodOption(String code, String name, String description) {}

    public record OrderDto(Long id, Long eventId, String eventName, LocalDateTime eventDate, String venueName,
                           String zoneName, int quantity, BigDecimal unitPrice, BigDecimal subtotal,
                           BigDecimal serviceFee, BigDecimal total, String status, String paymentMethod,
                           String cardLast4, String paymentRef, LocalDateTime createdAt) {}
}
