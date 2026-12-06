package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.config.RingPassProperties;
import com.ringpass.dto.HoldDtos.HoldDto;
import com.ringpass.dto.HoldDtos.HoldRequest;
import com.ringpass.model.*;
import com.ringpass.repository.EventZoneRepository;
import com.ringpass.repository.HoldRepository;
import com.ringpass.repository.UserRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Apartados de 10 minutos. Disponible = aforo − vendidos − apartados vigentes.
 * La zona se bloquea (FOR UPDATE) durante el apartado, así no hay sobreventa con compras simultáneas.
 */
@Service
@RequiredArgsConstructor
public class HoldService {
    private final EventZoneRepository zones;
    private final HoldRepository holds;
    private final UserRepository users;
    private final RmEventRepository rmEvents;
    private final FeeService fees;
    private final RingPassProperties props;
    private final Clock clock;

    @Transactional
    public HoldDto create(Long userId, HoldRequest r) {
        LocalDateTime now = LocalDateTime.now(clock);
        EventZone zone = zones.lockById(r.zoneId()).orElseThrow(() -> ApiException.notFound("Zona no encontrada."));
        EventSales sales = zone.getEventSales();
        checkOnSale(sales, now);
        if (r.quantity() > sales.getMaxPerOrder()) {
            throw ApiException.badRequest("Puedes comprar máximo " + sales.getMaxPerOrder() + " boletos por compra.");
        }
        // Un apartado a la vez por evento: el anterior se libera antes de contar disponibilidad.
        holds.activeForUserAndSales(userId, sales.getId()).forEach(h -> h.setStatus(HoldStatus.RELEASED));
        holds.flush();

        long available = zone.getCapacity() - zone.getSold() - holds.heldInZone(zone.getId(), now);
        if (available < r.quantity()) {
            throw ApiException.conflict(available <= 0
                    ? "Ya no hay lugares en " + zone.getZoneType().getName() + ". Prueba otra zona."
                    : "Solo quedan " + available + " lugares en " + zone.getZoneType().getName() + ".");
        }
        Hold h = new Hold();
        h.setUser(users.getReferenceById(userId));
        h.setZone(zone);
        h.setQuantity(r.quantity());
        h.setExpiresAt(now.plusMinutes(props.holdMinutesOrDefault()));
        holds.saveAndFlush(h);
        return view(h, now);
    }

    @Transactional(readOnly = true)
    public HoldDto get(Long userId, Long holdId) {
        return view(own(userId, holdId), LocalDateTime.now(clock));
    }

    @Transactional
    public void release(Long userId, Long holdId) {
        Hold h = own(userId, holdId);
        if (h.getStatus() == HoldStatus.ACTIVE) h.setStatus(HoldStatus.RELEASED);
    }

    /** Marca como vencidos los apartados viejos (limpieza; la disponibilidad ya los ignora por hora). */
    @Transactional
    public int expireOld() {
        return holds.expireOld(LocalDateTime.now(clock), HoldStatus.ACTIVE, HoldStatus.EXPIRED);
    }

    public Hold own(Long userId, Long holdId) {
        return holds.findOwn(holdId, userId).orElseThrow(() -> ApiException.notFound("Apartado no encontrado."));
    }

    public void checkOnSale(EventSales sales, LocalDateTime now) {
        if (sales.getSalesStatus() != SalesStatus.ON_SALE) {
            throw ApiException.conflict("La venta de este evento no está abierta.");
        }
        if (sales.getSalesStart() != null && now.isBefore(sales.getSalesStart())) {
            throw ApiException.conflict("La venta todavía no empieza.");
        }
        if (sales.getSalesEnd() != null && now.isAfter(sales.getSalesEnd())) {
            throw ApiException.conflict("La venta ya terminó.");
        }
    }

    HoldDto view(Hold h, LocalDateTime now) {
        EventZone z = h.getZone();
        EventSales s = z.getEventSales();
        RmEvent e = rmEvents.findById(s.getEventId()).orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
        FeeConfig f = fees.currentConfig();
        BigDecimal subtotal = FeeCalculator.money(z.getPrice().multiply(BigDecimal.valueOf(h.getQuantity())));
        BigDecimal fee = FeeCalculator.ticketFee(z.getPrice(), h.getQuantity(), f.getTicketFeePercent(), f.getTicketFeeFixed());
        String status = h.getStatus() == HoldStatus.ACTIVE && !h.getExpiresAt().isAfter(now) ? "EXPIRED" : h.getStatus().name();
        long left = Math.max(0, Duration.between(now, h.getExpiresAt()).toSeconds());
        return new HoldDto(h.getId(), e.getId(), e.getName(), e.getEventDate(), s.getVenue().getName(),
                z.getZoneType().getName(), h.getQuantity(), z.getPrice(), subtotal, fee, subtotal.add(fee), status,
                h.getExpiresAt(), "ACTIVE".equals(status) ? left : 0);
    }
}
