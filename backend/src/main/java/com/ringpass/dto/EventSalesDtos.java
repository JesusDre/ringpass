package com.ringpass.dto;

import com.ringpass.model.EventSales;
import com.ringpass.model.SalesStatus;
import com.ringpass.ringmatch.RmEvent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** DTOs de la habilitación de venta de eventos de RingMatch. */
public final class EventSalesDtos {
    private EventSalesDtos() {}

    public record EnableSalesRequest(
            @NotNull(message = "Elige el evento") Long eventId,
            @NotNull(message = "Elige el organizador") Long organizerId,
            @NotNull(message = "Elige el recinto") Long venueId) {}

    public record ReassignRequest(
            @NotNull(message = "Elige el organizador") Long organizerId,
            @NotNull(message = "Elige el recinto") Long venueId) {}

    /** Resumen de la venta (null si el evento todavía no la tiene habilitada). */
    public record SalesSummary(Long id, SalesStatus status, Long organizerId, String organizerName, Long venueId,
                               String venueName, int venueCapacity, LocalDateTime cancelledAt) {
        public static SalesSummary of(EventSales s) {
            if (s == null) return null;
            return new SalesSummary(s.getId(), s.getSalesStatus(), s.getOrganizer().getId(),
                    s.getOrganizer().getFullName(), s.getVenue().getId(), s.getVenue().getName(),
                    s.getVenue().getMaxCapacity(), s.getCancelledAt());
        }
    }

    /** Evento de RingMatch con su venta en RingPass (si existe). */
    public record RingMatchEventDto(Long eventId, String name, String description, LocalDateTime eventDate,
                                    String ringmatchVenue, String ringmatchStatus, long bouts, SalesSummary sales) {
        public static RingMatchEventDto of(RmEvent e, long bouts, EventSales s) {
            return new RingMatchEventDto(e.getId(), e.getName(), e.getDescription(), e.getEventDate(), e.getVenue(),
                    e.getStatus(), bouts, SalesSummary.of(s));
        }
    }
}
