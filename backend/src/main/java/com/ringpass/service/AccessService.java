package com.ringpass.service;

import com.ringpass.dto.AccessDtos.*;
import com.ringpass.model.EventSales;
import com.ringpass.model.SalesStatus;
import com.ringpass.model.Ticket;
import com.ringpass.repository.EventSalesRepository;
import com.ringpass.repository.TicketRepository;
import com.ringpass.repository.UserRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import com.ringpass.security.QrSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Validación de boletos en la entrada (RF-29 a RF-31, RN-07). */
@Service
@RequiredArgsConstructor
public class AccessService {
    private final QrSigner signer;
    private final TicketRepository tickets;
    private final EventSalesRepository sales;
    private final UserRepository users;
    private final RmEventRepository rmEvents;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    /** Eventos asignados al taquillero, con vendidos y accesos registrados. */
    @Transactional(readOnly = true)
    public List<StaffEvent> myEvents(Long staffId) {
        List<EventSales> list = sales.findAssignedToStaff(staffId);
        Map<Long, RmEvent> events = rmEvents.findAllByIdIn(list.stream().map(EventSales::getEventId).toList())
                .stream().collect(Collectors.toMap(RmEvent::getId, Function.identity()));
        return list.stream().filter(s -> events.containsKey(s.getEventId())).map(s -> {
            RmEvent e = events.get(s.getEventId());
            Map<String, Object> c = jdbc.queryForMap("SELECT COUNT(*) AS sold, COALESCE(SUM(CASE WHEN t.status = 'USED' THEN 1 ELSE 0 END), 0) AS used "
                    + "FROM tickets t JOIN orders o ON o.id = t.order_id WHERE o.event_sales_id = ? AND t.status <> 'CANCELLED'", s.getId());
            return new StaffEvent(e.getId(), e.getName(), e.getEventDate(), s.getVenue().getName(), s.getSalesStatus().name(),
                    ((Number) c.get("sold")).longValue(), ((Number) c.get("used")).longValue());
        }).sorted(Comparator.comparing(StaffEvent::eventDate)).toList();
    }

    /** Valida un QR: Válido (y lo marca usado), Ya usado (con la hora) o Inválido. */
    @Transactional
    public ValidateResponse validate(Long staffId, ValidateRequest r) {
        var parsed = signer.verify(r.qr());
        if (parsed.isEmpty()) return ValidateResponse.invalid("Código no válido o alterado.");

        Ticket t = tickets.lockById(parsed.get().ticketId()).orElse(null);
        if (t == null || !t.getCode().equals(parsed.get().code())) return ValidateResponse.invalid("El boleto no existe.");

        EventSales s = t.getOrder().getEventSales();
        if (!s.getEventId().equals(r.eventId())) return ValidateResponse.invalid("Este boleto es de otro evento.");
        if (!sales.isStaffAssigned(s.getId(), staffId)) {
            return ValidateResponse.invalid("No estás asignado a este evento.");
        }
        if (s.getSalesStatus() == SalesStatus.CANCELLED || "CANCELLED".equals(t.getStatus())) {
            return ValidateResponse.invalid("Boleto cancelado: el evento se canceló o la compra se reembolsó.");
        }
        String zone = t.getZone().getZoneType().getName();
        int of = t.getOrder().getQuantity();
        if ("USED".equals(t.getStatus())) {
            return new ValidateResponse(Result.ALREADY_USED, "Este boleto ya se usó.", t.getId(), zone, t.getSeq(), of, t.getUsedAt());
        }
        t.setStatus("USED");
        t.setUsedAt(LocalDateTime.now(clock));
        t.setUsedBy(users.getReferenceById(staffId));
        return new ValidateResponse(Result.VALID, "Acceso permitido.", t.getId(), zone, t.getSeq(), of, t.getUsedAt());
    }
}
