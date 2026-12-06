package com.ringpass.dto;

import com.ringpass.model.EventSales;
import com.ringpass.model.EventZone;
import com.ringpass.model.SalesStatus;
import com.ringpass.model.Venue;
import com.ringpass.ringmatch.RmBout;
import com.ringpass.ringmatch.RmBoxer;
import com.ringpass.ringmatch.RmEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Vistas públicas (sin sesión) del catálogo de eventos. Solo datos que puede ver cualquiera. */
public final class PublicEventDtos {
    private PublicEventDtos() {}

    /** Menos de este porcentaje del aforo disponible se marca como "quedan pocos". */
    static final double LOW_STOCK_RATIO = 0.10;

    public record VenueInfo(String name, String address, String city, String state) {
        public static VenueInfo of(Venue v) {
            return new VenueInfo(v.getName(), v.getAddress(), v.getCity(), v.getState());
        }
    }

    public record EventCard(Long eventId, String name, LocalDateTime eventDate, String venueName, String city,
                            String state, SalesStatus salesStatus, LocalDateTime salesStart, BigDecimal minPrice,
                            long available, long bouts) {
        public static EventCard of(EventSales s, RmEvent e, BigDecimal minPrice, long available, long bouts) {
            return new EventCard(e.getId(), e.getName(), e.getEventDate(), s.getVenue().getName(),
                    s.getVenue().getCity(), s.getVenue().getState(), s.getSalesStatus(), s.getSalesStart(),
                    minPrice, available, bouts);
        }
    }

    public record ZoneInfo(Long id, String name, String description, BigDecimal price, int available,
                           boolean lowStock, boolean soldOut) {
        public static ZoneInfo of(EventZone z, long held) {
            int available = (int) Math.max(0, z.getAvailable() - held);
            return new ZoneInfo(z.getId(), z.getZoneType().getName(), z.getZoneType().getDescription(), z.getPrice(),
                    available, available > 0 && available <= Math.max(1, z.getCapacity() * LOW_STOCK_RATIO),
                    available == 0);
        }
    }

    public record Fighter(Long id, String name, String gym) {
        static Fighter of(RmBoxer b) {
            return new Fighter(b.getId(), b.getFullName(), b.getGym() == null ? null : b.getGym().getName());
        }
    }

    public record Bout(Long id, int order, int rounds, String category, Fighter red, Fighter blue) {
        public static Bout of(RmBout b) {
            return new Bout(b.getId(), b.getBoutOrder(), b.getRounds(),
                    b.getWeightCategory() == null ? null : b.getWeightCategory().getName(),
                    Fighter.of(b.getRedCorner()), Fighter.of(b.getBlueCorner()));
        }
    }

    public record EventDetail(Long eventId, String name, String description, LocalDateTime eventDate,
                              VenueInfo venue, SalesStatus salesStatus, LocalDateTime salesStart,
                              LocalDateTime salesEnd, int maxPerOrder, LocalDateTime cancelledAt,
                              List<ZoneInfo> zones, List<Bout> card) {}
}
