package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.dto.DonationDtos.BoxerBalance;
import com.ringpass.dto.ReportDtos.*;
import com.ringpass.model.EventSales;
import com.ringpass.repository.EventSalesRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reportes de ventas, accesos y donaciones (RF-38 a RF-40). Consultas agregadas con SQL. */
@Service
@RequiredArgsConstructor
public class ReportService {
    private final JdbcTemplate jdbc;
    private final EventSalesRepository sales;
    private final RmEventRepository rmEvents;
    private final DonationService donations;

    @Transactional(readOnly = true)
    public EventReport forOrganizer(Long organizerId, Long eventId) {
        EventSales s = sales.findByEventIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> ApiException.notFound("Evento no encontrado."));
        RmEvent e = rmEvents.findById(eventId).orElseThrow(() -> ApiException.notFound("Evento no encontrado."));

        List<ZoneReport> zones = jdbc.query("""
                SELECT t.name, z.price, z.capacity, z.sold,
                       COALESCE((SELECT SUM(o.subtotal) FROM orders o WHERE o.event_zone_id = z.id AND o.status = 'PAID'), 0) AS revenue
                FROM event_zones z JOIN zone_types t ON t.id = z.zone_type_id
                WHERE z.event_sales_id = ? ORDER BY t.sort_order, t.name
                """, (rs, i) -> new ZoneReport(rs.getString(1), rs.getBigDecimal(2), rs.getInt(3), rs.getLong(4),
                Math.max(0, rs.getInt(3) - rs.getLong(4)), rs.getBigDecimal(5)), s.getId());

        Map<String, Object> o = jdbc.queryForMap("""
                SELECT COALESCE(SUM(CASE WHEN status = 'PAID' THEN subtotal END), 0) AS revenue,
                       COALESCE(SUM(CASE WHEN status = 'PAID' THEN service_fee END), 0) AS fees,
                       COALESCE(SUM(CASE WHEN status = 'PAID' THEN quantity END), 0) AS sold,
                       COALESCE(SUM(CASE WHEN status = 'REFUNDED' THEN 1 END), 0) AS refunded
                FROM orders WHERE event_sales_id = ?
                """, s.getId());
        Long accesses = jdbc.queryForObject("""
                SELECT COUNT(*) FROM tickets t JOIN orders o ON o.id = t.order_id
                WHERE o.event_sales_id = ? AND t.status = 'USED'
                """, Long.class, s.getId());
        List<FighterDonations> dons = jdbc.query("""
                SELECT MAX(boxer_name), COUNT(*), SUM(amount) FROM donations WHERE event_id = ?
                GROUP BY boxer_id ORDER BY SUM(amount) DESC
                """, (rs, i) -> new FighterDonations(rs.getString(1), rs.getLong(2), rs.getBigDecimal(3)), eventId);
        BigDecimal donTotal = dons.stream().map(FighterDonations::total).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new EventReport(e.getId(), e.getName(), e.getEventDate(), s.getSalesStatus().name(),
                num(o.get("sold")).longValue(), accesses == null ? 0 : accesses, dec(o.get("revenue")), dec(o.get("fees")),
                num(o.get("refunded")).longValue(), donTotal, zones, dons);
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard() {
        Map<String, Object> t = jdbc.queryForMap("""
                SELECT (SELECT COUNT(*) FROM event_sales WHERE sales_status = 'ON_SALE') AS on_sale,
                       (SELECT COALESCE(SUM(quantity), 0) FROM orders WHERE status = 'PAID') AS sold,
                       (SELECT COALESCE(SUM(subtotal), 0) FROM orders WHERE status = 'PAID') AS revenue,
                       (SELECT COALESCE(SUM(service_fee), 0) FROM orders WHERE status = 'PAID') AS fees,
                       (SELECT COALESCE(SUM(amount), 0) FROM donations) AS don_gross,
                       (SELECT COALESCE(SUM(platform_fee), 0) FROM donations) AS don_fees,
                       (SELECT COUNT(*) FROM users WHERE role = 'FAN') AS fans,
                       (SELECT COUNT(*) FROM users WHERE role = 'ORGANIZER') AS organizers
                """);
        BigDecimal pending = donations.balances().stream().map(BoxerBalance::pending).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Object[]> rows = jdbc.query("""
                SELECT s.event_id, CONCAT(u.first_name, ' ', u.last_name), s.sales_status,
                       COALESCE((SELECT SUM(o.quantity) FROM orders o WHERE o.event_sales_id = s.id AND o.status = 'PAID'), 0),
                       COALESCE((SELECT SUM(o.subtotal) FROM orders o WHERE o.event_sales_id = s.id AND o.status = 'PAID'), 0),
                       COALESCE((SELECT SUM(o.service_fee) FROM orders o WHERE o.event_sales_id = s.id AND o.status = 'PAID'), 0),
                       COALESCE((SELECT SUM(d.amount) FROM donations d WHERE d.event_sales_id = s.id), 0)
                FROM event_sales s JOIN users u ON u.id = s.organizer_id
                """, (rs, i) -> new Object[]{rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4),
                rs.getBigDecimal(5), rs.getBigDecimal(6), rs.getBigDecimal(7)});
        Map<Long, RmEvent> events = rmEvents.findAllByIdIn(rows.stream().map(r -> (Long) r[0]).toList()).stream()
                .collect(Collectors.toMap(RmEvent::getId, Function.identity()));
        List<EventRow> list = rows.stream().map(r -> {
            RmEvent e = events.get((Long) r[0]);
            return new EventRow((Long) r[0], e == null ? "Evento " + r[0] : e.getName(), e == null ? null : e.getEventDate(),
                    (String) r[1], (String) r[2], (Long) r[3], (BigDecimal) r[4], (BigDecimal) r[5], (BigDecimal) r[6]);
        }).sorted(Comparator.comparing(EventRow::eventDate, Comparator.nullsLast(Comparator.reverseOrder()))).toList();

        return new Dashboard(num(t.get("on_sale")).longValue(), num(t.get("sold")).longValue(), dec(t.get("revenue")),
                dec(t.get("fees")), dec(t.get("don_gross")), dec(t.get("don_fees")), FeeCalculator.money(pending),
                num(t.get("fans")).longValue(), num(t.get("organizers")).longValue(), list);
    }

    // ---------- CSV (RF-40) ----------
    public String eventCsv(EventReport r) {
        StringBuilder sb = new StringBuilder();
        sb.append(csv("Evento", r.eventName())).append(csv("Fecha", String.valueOf(r.eventDate())))
                .append(csv("Boletos vendidos", r.ticketsSold())).append(csv("Accesos", r.accesses()))
                .append(csv("Ingresos por boletos", r.revenue())).append(csv("Cargos por servicio", r.serviceFees()))
                .append(csv("Donaciones", r.donationsTotal())).append("\n")
                .append(csv("Zona", "Precio", "Aforo", "Vendidos", "Disponibles", "Ingresos"));
        r.zones().forEach(z -> sb.append(csv(z.zone(), z.price(), z.capacity(), z.sold(), z.available(), z.revenue())));
        sb.append("\n").append(csv("Peleador", "Donaciones", "Total donado"));
        r.donations().forEach(d -> sb.append(csv(d.boxerName(), d.donations(), d.total())));
        return sb.toString();
    }

    public String dashboardCsv(Dashboard d) {
        StringBuilder sb = new StringBuilder(csv("Evento", "Fecha", "Organizador", "Estado", "Boletos", "Ingresos",
                "Cargos por servicio", "Donaciones"));
        d.events().forEach(e -> sb.append(csv(e.eventName(), String.valueOf(e.eventDate()), e.organizer(), e.salesStatus(),
                e.ticketsSold(), e.revenue(), e.serviceFees(), e.donations())));
        return sb.toString();
    }

    /** Una línea CSV; las celdas que podrían ser fórmulas en Excel se escapan (inyección CSV). */
    static String csv(Object... cells) {
        return Arrays.stream(cells).map(c -> {
            String v = c == null ? "" : c.toString();
            if (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0 && !(c instanceof Number)) v = "'" + v;
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }).collect(Collectors.joining(",")) + "\n";
    }

    private static Number num(Object o) { return o == null ? 0 : (Number) o; }

    private static BigDecimal dec(Object o) {
        return o == null ? BigDecimal.ZERO.setScale(2) : FeeCalculator.money(new BigDecimal(o.toString()));
    }
}
