package com.ringpass.dto;

import java.time.LocalDateTime;

public final class TicketDtos {
    private TicketDtos() {}

    /** Boleto del aficionado con el contenido firmado de su QR. */
    public record TicketDto(Long id, Long orderId, int seq, int ofTotal, Long eventId, String eventName,
                            LocalDateTime eventDate, String venueName, String venueAddress, String zoneName,
                            String status, LocalDateTime usedAt, String qr) {}
}
