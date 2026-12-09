package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.dto.SalesConfigDtos.*;
import com.ringpass.model.*;
import com.ringpass.repository.EventSalesRepository;
import com.ringpass.repository.EventZoneRepository;
import com.ringpass.repository.UserRepository;
import com.ringpass.repository.ZoneTypeRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** El organizador configura la venta de SUS eventos: zonas, ventana, estado y taquilleros. */
@Service
@RequiredArgsConstructor
public class SalesConfigService {
    private final EventSalesRepository sales;
    private final EventZoneRepository zones;
    private final ZoneTypeRepository zoneTypes;
    private final UserRepository users;
    private final RmEventRepository rmEvents;
    private final Clock clock;

    @Transactional(readOnly = true)
    public SalesConfig get(Long organizerId, Long eventId) {
        return view(load(organizerId, eventId));
    }

    @Transactional(readOnly = true)
    public List<ZoneTypeOption> zoneTypeOptions() {
        return zoneTypes.search(null, true, PageRequest.of(0, 100, Sort.by("sortOrder"))).stream()
                .map(z -> new ZoneTypeOption(z.getId(), z.getName(), z.getDescription())).toList();
    }

    /** Reemplaza las zonas: agrega, cambia o quita, respetando lo ya vendido y el aforo del recinto. */
    @Transactional
    public SalesConfig saveZones(Long organizerId, Long eventId, ZonesRequest r) {
        EventSales s = loadEditable(organizerId, eventId);
        Map<Long, EventZone> current = zones.findForSales(s.getId()).stream()
                .collect(Collectors.toMap(z -> z.getZoneType().getId(), Function.identity()));

        Set<Long> seen = new HashSet<>();
        int total = 0;
        for (int i = 0; i < r.zones().size(); i++) {
            ZoneRequest z = r.zones().get(i);
            if (!seen.add(z.zoneTypeId())) {
                throw new FieldException("zones[" + i + "].zoneTypeId", "Ese tipo de zona está repetido.");
            }
            EventZone existing = current.get(z.zoneTypeId());
            if (existing != null && z.capacity() < existing.getSold()) {
                throw new FieldException("zones[" + i + "].capacity",
                        "Ya se vendieron " + existing.getSold() + " lugares; el aforo no puede ser menor.");
            }
            total += z.capacity();
        }
        if (total > s.getVenue().getMaxCapacity()) {
            throw new FieldException("zones", "La suma de aforos (" + total + ") supera el aforo del recinto ("
                    + s.getVenue().getMaxCapacity() + ").");
        }
        for (EventZone old : current.values()) {
            if (!seen.contains(old.getZoneType().getId())) {
                if (old.getSold() > 0) {
                    throw new FieldException("zones", "No puedes quitar la zona " + old.getZoneType().getName()
                            + ": ya tiene boletos vendidos.");
                }
                zones.delete(old);
            }
        }
        for (ZoneRequest z : r.zones()) {
            EventZone e = current.get(z.zoneTypeId());
            if (e == null) {
                ZoneType t = zoneTypes.findById(z.zoneTypeId()).filter(ZoneType::isActive)
                        .orElseThrow(() -> new FieldException("zones", "Elige tipos de zona activos."));
                e = new EventZone();
                e.setEventSales(s);
                e.setZoneType(t);
            }
            e.setPrice(FeeCalculator.money(z.price()));
            e.setCapacity(z.capacity());
            zones.save(e);
        }
        zones.flush();
        if (s.getSalesStatus() == SalesStatus.ON_SALE && r.zones().isEmpty()) {
            s.setSalesStatus(SalesStatus.PAUSED);
        }
        return view(s);
    }

    @Transactional
    public SalesConfig saveSettings(Long organizerId, Long eventId, SettingsRequest r) {
        EventSales s = loadEditable(organizerId, eventId);
        RmEvent e = event(s);
        LocalDateTime start = r.salesStart() == null ? null : r.salesStart().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime end = r.salesEnd().truncatedTo(ChronoUnit.MINUTES);
        if (start != null && !start.isBefore(end)) {
            throw new FieldException("salesStart", "El inicio debe ser antes del fin de la venta.");
        }
        if (end.isAfter(e.getEventDate())) {
            throw new FieldException("salesEnd", "La venta debe terminar antes de que empiece el evento.");
        }
        if (end.isBefore(LocalDateTime.now(clock))) {
            throw new FieldException("salesEnd", "La venta no puede terminar en el pasado.");
        }
        s.setSalesStart(start);
        s.setSalesEnd(end);
        s.setMaxPerOrder(r.maxPerOrder());
        return view(s);
    }

    @Transactional
    public SalesConfig changeStatus(Long organizerId, Long eventId, Action action) {
        EventSales s = loadEditable(organizerId, eventId);
        switch (action) {
            case PUBLISH -> {
                if (s.getSalesStatus() != SalesStatus.DRAFT) throw ApiException.conflict("La venta ya se publicó.");
                List<String> missing = missingToPublish(s);
                if (!missing.isEmpty()) throw ApiException.conflict("Antes de publicar: " + String.join("; ", missing) + ".");
                s.setSalesStatus(SalesStatus.ON_SALE);
            }
            case PAUSE -> {
                if (s.getSalesStatus() != SalesStatus.ON_SALE) throw ApiException.conflict("Solo se puede pausar una venta abierta.");
                s.setSalesStatus(SalesStatus.PAUSED);
            }
            case RESUME -> {
                if (s.getSalesStatus() != SalesStatus.PAUSED) throw ApiException.conflict("Solo se puede reanudar una venta pausada.");
                List<String> missing = missingToPublish(s);
                if (!missing.isEmpty()) throw ApiException.conflict("Antes de reanudar: " + String.join("; ", missing) + ".");
                s.setSalesStatus(SalesStatus.ON_SALE);
            }
        }
        return view(s);
    }

    /** Asigna taquilleros (solo los propios y activos) al evento. */
    @Transactional
    public SalesConfig saveStaff(Long organizerId, Long eventId, StaffRequest r) {
        EventSales s = loadEditable(organizerId, eventId);
        Set<User> chosen = new HashSet<>();
        for (Long id : new HashSet<>(r.staffIds())) {
            User u = users.findByIdAndOrganizerId(id, organizerId)
                    .filter(x -> x.getRole() == Role.STAFF && x.isActive())
                    .orElseThrow(() -> new FieldException("staffIds", "Elige solo taquilleros tuyos y activos."));
            chosen.add(u);
        }
        s.getStaff().clear();
        s.getStaff().addAll(chosen);
        return view(s);
    }

    // ---------- Apoyo ----------
    private EventSales load(Long organizerId, Long eventId) {
        return sales.findByEventIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
    }

    private EventSales loadEditable(Long organizerId, Long eventId) {
        EventSales s = load(organizerId, eventId);
        if (s.getSalesStatus() == SalesStatus.CANCELLED) {
            throw ApiException.conflict("El evento se canceló en RingMatch; ya no se puede modificar.");
        }
        if (s.getSalesStatus() == SalesStatus.CLOSED) throw ApiException.conflict("La venta ya cerró.");
        return s;
    }

    private RmEvent event(EventSales s) {
        return rmEvents.findById(s.getEventId()).orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
    }

    private List<String> missingToPublish(EventSales s) {
        List<String> missing = new ArrayList<>();
        if (zones.findForSales(s.getId()).isEmpty()) missing.add("agrega al menos una zona con precio");
        if (s.getSalesEnd() == null) missing.add("define hasta cuándo se vende");
        else if (s.getSalesEnd().isBefore(LocalDateTime.now(clock))) missing.add("la fecha de fin de venta ya pasó");
        RmEvent e = rmEvents.findById(s.getEventId()).orElse(null);
        if (e == null || !RmEvent.SELLABLE.contains(e.getStatus())) missing.add("el evento debe estar publicado en RingMatch");
        return missing;
    }

    private SalesConfig view(EventSales s) {
        RmEvent e = event(s);
        List<ZoneDto> zs = zones.findForSales(s.getId()).stream()
                .map(z -> new ZoneDto(z.getId(), z.getZoneType().getId(), z.getZoneType().getName(), z.getPrice(),
                        z.getCapacity(), z.getSold()))
                .toList();
        Set<Long> assigned = s.getStaff().stream().map(User::getId).collect(Collectors.toSet());
        List<StaffOption> staff = users.search(null, Role.STAFF, null, s.getOrganizer().getId(),
                        PageRequest.of(0, 200, Sort.by("firstName"))).stream()
                .map(u -> new StaffOption(u.getId(), u.getFullName(), u.getEmail(), u.isActive(), assigned.contains(u.getId())))
                .toList();
        return new SalesConfig(e.getId(), e.getName(), e.getEventDate(), s.getSalesStatus().name(),
                s.getVenue().getName(), s.getVenue().getMaxCapacity(), s.getSalesStart(), s.getSalesEnd(),
                s.getMaxPerOrder(), zs, staff,
                s.getSalesStatus() == SalesStatus.DRAFT ? missingToPublish(s) : List.of());
    }
}
