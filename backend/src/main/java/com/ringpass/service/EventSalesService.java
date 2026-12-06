package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.common.PageResponse;
import com.ringpass.common.Search;
import com.ringpass.dto.EventSalesDtos.EnableSalesRequest;
import com.ringpass.dto.EventSalesDtos.ReassignRequest;
import com.ringpass.dto.EventSalesDtos.RingMatchEventDto;
import com.ringpass.model.*;
import com.ringpass.repository.EventSalesRepository;
import com.ringpass.repository.UserRepository;
import com.ringpass.repository.VenueRepository;
import com.ringpass.ringmatch.RmBoutRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Une los eventos de RingMatch (solo lectura) con su venta en RingPass (event_sales).
 * El SuperAdmin habilita la venta asignando organizador y recinto; el organizador la configura (#15).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventSalesService {
    private final RmEventRepository rmEvents;
    private final RmBoutRepository rmBouts;
    private final EventSalesRepository sales;
    private final UserRepository users;
    private final VenueRepository venues;
    private final Clock clock;
    private final RefundService refunds;

    // ---------- SuperAdmin ----------
    /** Próximos eventos de RingMatch que pueden venderse, con su venta si ya existe. */
    @Transactional(readOnly = true)
    public PageResponse<RingMatchEventDto> upcoming(String q, int page, int size) {
        Page<RmEvent> p = rmEvents.searchUpcoming(RmEvent.SELLABLE, LocalDateTime.now(clock), Search.like(q),
                Search.page(page, size, Sort.by("eventDate")));
        return PageResponse.of(p, withSalesAndBouts(p.getContent()));
    }

    @Transactional
    public RingMatchEventDto enable(EnableSalesRequest r) {
        RmEvent e = rmEvents.findById(r.eventId())
                .orElseThrow(() -> new FieldException("eventId", "Ese evento no existe en RingMatch."));
        if (!RmEvent.SELLABLE.contains(e.getStatus())) {
            throw new FieldException("eventId", "Solo se pueden vender eventos publicados en RingMatch.");
        }
        if (e.getEventDate() == null || e.getEventDate().isBefore(LocalDateTime.now(clock))) {
            throw new FieldException("eventId", "El evento ya pasó.");
        }
        if (sales.existsByEventId(e.getId())) {
            throw ApiException.conflict("La venta de este evento ya está habilitada.");
        }
        EventSales s = new EventSales();
        s.setEventId(e.getId());
        assign(s, r.organizerId(), r.venueId());
        try {
            sales.saveAndFlush(s);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("La venta de este evento ya está habilitada.");
        }
        return RingMatchEventDto.of(e, boutsOf(List.of(e.getId())).getOrDefault(e.getId(), 0L), s);
    }

    /** Cambia organizador o recinto (no si el evento se canceló). */
    @Transactional
    public RingMatchEventDto reassign(Long salesId, ReassignRequest r) {
        EventSales s = sales.findById(salesId).orElseThrow(() -> ApiException.notFound("Venta no encontrada."));
        if (s.getSalesStatus() == SalesStatus.CANCELLED) {
            throw ApiException.conflict("El evento se canceló en RingMatch; ya no se puede modificar.");
        }
        assign(s, r.organizerId(), r.venueId());
        RmEvent e = rmEvents.findById(s.getEventId())
                .orElseThrow(() -> ApiException.notFound("El evento ya no existe en RingMatch."));
        return RingMatchEventDto.of(e, boutsOf(List.of(e.getId())).getOrDefault(e.getId(), 0L), s);
    }

    // ---------- Organizador ----------
    /** Eventos que el SuperAdmin asignó al organizador (incluye pasados y cancelados). */
    @Transactional(readOnly = true)
    public List<RingMatchEventDto> mine(Long organizerId) {
        List<EventSales> mine = sales.findAllByOrganizerIdOrderByIdDesc(organizerId);
        Map<Long, RmEvent> byId = rmEvents.findAllByIdIn(mine.stream().map(EventSales::getEventId).toList())
                .stream().collect(Collectors.toMap(RmEvent::getId, Function.identity()));
        Map<Long, Long> bouts = boutsOf(byId.keySet());
        return mine.stream()
                .filter(s -> byId.containsKey(s.getEventId()))
                .map(s -> RingMatchEventDto.of(byId.get(s.getEventId()), bouts.getOrDefault(s.getEventId(), 0L), s))
                .sorted(Comparator.comparing(RingMatchEventDto::eventDate))
                .toList();
    }

    // ---------- Vigilancia de cancelaciones ----------
    /**
     * Suspende la venta de los eventos que se cancelaron en RingMatch y reembolsa sus órdenes pagadas.
     * Devuelve cuántos eventos cambió.
     */
    @Transactional
    public int suspendCancelledEvents() {
        List<EventSales> active = sales.findAllBySalesStatusNot(SalesStatus.CANCELLED);
        if (active.isEmpty()) return 0;
        Map<Long, RmEvent> byId = rmEvents.findAllByIdIn(active.stream().map(EventSales::getEventId).toList())
                .stream().collect(Collectors.toMap(RmEvent::getId, Function.identity()));
        int changed = 0;
        for (EventSales s : active) {
            RmEvent e = byId.get(s.getEventId());
            // Si RingMatch borró el evento también se trata como cancelado.
            if (e == null || RmEvent.CANCELLED.equals(e.getStatus())) {
                s.setSalesStatus(SalesStatus.CANCELLED);
                s.setCancelledAt(LocalDateTime.now(clock));
                int refunded = refunds.refundAll(s);
                changed++;
                log.warn("Venta {} suspendida: el evento {} se canceló en RingMatch; {} órdenes reembolsadas",
                        s.getId(), s.getEventId(), refunded);
            }
        }
        return changed;
    }

    // ---------- Apoyo ----------
    private void assign(EventSales s, Long organizerId, Long venueId) {
        User org = users.findById(organizerId)
                .filter(u -> u.getRole() == Role.ORGANIZER)
                .orElseThrow(() -> new FieldException("organizerId", "Elige un organizador válido."));
        if (!org.isActive()) throw new FieldException("organizerId", "Ese organizador está desactivado.");
        Venue v = venues.findById(venueId)
                .orElseThrow(() -> new FieldException("venueId", "Elige un recinto válido."));
        if (!v.isActive()) throw new FieldException("venueId", "Ese recinto está desactivado.");
        s.setOrganizer(org);
        s.setVenue(v);
    }

    private Function<RmEvent, RingMatchEventDto> withSalesAndBouts(List<RmEvent> events) {
        List<Long> ids = events.stream().map(RmEvent::getId).toList();
        Map<Long, EventSales> byEvent = sales.findAllByEventIdIn(ids).stream()
                .collect(Collectors.toMap(EventSales::getEventId, Function.identity()));
        Map<Long, Long> bouts = boutsOf(ids);
        return e -> RingMatchEventDto.of(e, bouts.getOrDefault(e.getId(), 0L), byEvent.get(e.getId()));
    }

    private Map<Long, Long> boutsOf(Collection<Long> eventIds) {
        if (eventIds.isEmpty()) return Map.of();
        Map<Long, Long> m = new HashMap<>();
        for (Object[] row : rmBouts.countByEvent(eventIds)) m.put((Long) row[0], (Long) row[1]);
        return m;
    }
}
