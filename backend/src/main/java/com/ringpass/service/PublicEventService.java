package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.PageResponse;
import com.ringpass.common.Search;
import com.ringpass.dto.PublicEventDtos.*;
import com.ringpass.model.EventSales;
import com.ringpass.model.SalesStatus;
import com.ringpass.repository.EventSalesRepository;
import com.ringpass.repository.EventZoneRepository;
import com.ringpass.ringmatch.RmBoutRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Catálogo público: eventos con venta abierta o pausada, su detalle, zonas y cartelera. */
@Service
@RequiredArgsConstructor
public class PublicEventService {
    /** Estados que aparecen en el catálogo. */
    static final Set<SalesStatus> LISTED = EnumSet.of(SalesStatus.ON_SALE, SalesStatus.PAUSED);
    /** Estados cuyo detalle se puede abrir con el enlace (incluye cancelados para avisar). */
    static final Set<SalesStatus> VISIBLE = EnumSet.of(SalesStatus.ON_SALE, SalesStatus.PAUSED,
            SalesStatus.CLOSED, SalesStatus.CANCELLED);

    private final EventSalesRepository sales;
    private final EventZoneRepository zones;
    private final RmEventRepository rmEvents;
    private final RmBoutRepository rmBouts;
    private final com.ringpass.repository.HoldRepository holds;
    private final Clock clock;

    /**
     * @param from fecha mínima (por defecto hoy); @param to fecha máxima incluida (opcional)
     */
    @Transactional(readOnly = true)
    public PageResponse<EventCard> catalog(String q, String state, LocalDate from, LocalDate to, int page, int size) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime start = from == null || from.atStartOfDay().isBefore(now) ? now : from.atStartOfDay();
        LocalDateTime end = to == null ? null : to.plusDays(1).atStartOfDay();
        String st = state == null || state.isBlank() ? null : state.trim();
        var pageable = Search.page(page, size, org.springframework.data.domain.Sort.unsorted());
        Page<Object[]> p = sales.publicCatalog(LISTED, start, end, st, Search.like(q),
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));

        List<Long> salesIds = p.getContent().stream().map(r -> ((EventSales) r[0]).getId()).toList();
        List<Long> eventIds = p.getContent().stream().map(r -> ((RmEvent) r[1]).getId()).toList();
        Map<Long, Object[]> summary = new HashMap<>();
        if (!salesIds.isEmpty()) zones.summaryBySales(salesIds).forEach(r -> summary.put((Long) r[0], r));
        Map<Long, Long> bouts = new HashMap<>();
        if (!eventIds.isEmpty()) rmBouts.countByEvent(eventIds).forEach(r -> bouts.put((Long) r[0], (Long) r[1]));

        return PageResponse.of(p, r -> {
            EventSales s = (EventSales) r[0];
            RmEvent e = (RmEvent) r[1];
            Object[] z = summary.get(s.getId());
            BigDecimal min = z == null ? null : (BigDecimal) z[1];
            long available = z == null ? 0 : ((Number) z[2]).longValue();
            return EventCard.of(s, e, min, available, bouts.getOrDefault(e.getId(), 0L));
        });
    }

    @Transactional(readOnly = true)
    public List<String> states() {
        return sales.catalogStates(LISTED, LocalDateTime.now(clock));
    }

    @Transactional(readOnly = true)
    public EventDetail detail(Long eventId) {
        EventSales s = sales.findByEventId(eventId)
                .filter(x -> VISIBLE.contains(x.getSalesStatus()))
                .orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
        RmEvent e = rmEvents.findById(eventId).orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
        var zs = zones.findForSales(s.getId());
        Map<Long, Long> held = new HashMap<>();
        if (!zs.isEmpty()) {
            holds.heldByZone(zs.stream().map(com.ringpass.model.EventZone::getId).toList(), LocalDateTime.now(clock))
                    .forEach(r -> held.put((Long) r[0], ((Number) r[1]).longValue()));
        }
        List<ZoneInfo> zoneInfo = zs.stream().map(z -> ZoneInfo.of(z, held.getOrDefault(z.getId(), 0L))).toList();
        List<Bout> card = rmBouts.card(eventId).stream().map(Bout::of).toList();
        return new EventDetail(e.getId(), e.getName(), e.getDescription(), e.getEventDate(),
                VenueInfo.of(s.getVenue()), s.getSalesStatus(), s.getSalesStart(), s.getSalesEnd(),
                s.getMaxPerOrder(), s.getCancelledAt(), zoneInfo, card);
    }
}
