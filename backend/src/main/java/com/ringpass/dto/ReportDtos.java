package com.ringpass.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}

    public record ZoneReport(String zone, BigDecimal price, int capacity, long sold, long available, BigDecimal revenue) {}

    public record FighterDonations(String boxerName, long donations, BigDecimal total) {}

    /** Reporte de un evento para su organizador (RF-38). */
    public record EventReport(Long eventId, String eventName, LocalDateTime eventDate, String salesStatus,
                              long ticketsSold, long accesses, BigDecimal revenue, BigDecimal serviceFees,
                              long refundedOrders, BigDecimal donationsTotal, List<ZoneReport> zones,
                              List<FighterDonations> donations) {}

    public record EventRow(Long eventId, String eventName, LocalDateTime eventDate, String organizer, String salesStatus,
                           long ticketsSold, BigDecimal revenue, BigDecimal serviceFees, BigDecimal donations) {}

    /** Tablero global del SuperAdmin (RF-39). */
    public record Dashboard(long eventsOnSale, long ticketsSold, BigDecimal revenue, BigDecimal serviceFees,
                            BigDecimal donationsGross, BigDecimal donationFees, BigDecimal pendingPayouts,
                            long fans, long organizers, List<EventRow> events) {}
}
