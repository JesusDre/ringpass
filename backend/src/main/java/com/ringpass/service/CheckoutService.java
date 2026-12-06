package com.ringpass.service;

import com.ringpass.common.ApiException;
import com.ringpass.common.FieldException;
import com.ringpass.dto.OrderDtos.*;
import com.ringpass.model.*;
import com.ringpass.payment.PaymentGateway;
import com.ringpass.payment.PaymentGateway.Card;
import com.ringpass.payment.PaymentGateway.ChargeRequest;
import com.ringpass.payment.PaymentGateway.ChargeResult;
import com.ringpass.payment.SandboxGateway;
import com.ringpass.repository.*;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Paga un apartado: bloquea la zona, verifica que el apartado siga vigente, cobra en la pasarela
 * sandbox y, si se aprueba, crea la orden, suma los vendidos y emite los boletos.
 * Es idempotente: pagar dos veces el mismo apartado devuelve la misma orden sin cobrar de nuevo.
 */
@Service
@RequiredArgsConstructor
public class CheckoutService {
    private final HoldRepository holds;
    private final EventZoneRepository zones;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final PaymentMethodRepository methods;
    private final UserRepository users;
    private final RmEventRepository rmEvents;
    private final FeeService fees;
    private final HoldService holdService;
    private final PaymentGateway gateway;
    private final PaymentRecorder recorder;
    private final TicketIssuer tickets;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<PaymentMethodOption> methods() {
        return methods.findAllByActiveTrueOrderByName().stream()
                .filter(m -> SandboxGateway.CARD.equals(m.getCode()) || SandboxGateway.TRANSFER.equals(m.getCode()))
                .map(m -> new PaymentMethodOption(m.getCode(), m.getName(), m.getDescription())).toList();
    }

    @Transactional
    public OrderDto checkout(Long userId, Long holdId, CheckoutRequest r) {
        Hold hold = holdService.own(userId, holdId);
        EventZone zone = zones.lockById(hold.getZone().getId())
                .orElseThrow(() -> ApiException.notFound("Zona no encontrada."));
        var existing = orders.findByHoldId(holdId);
        if (existing.isPresent()) return view(existing.get(), event(existing.get().getEventSales()));

        LocalDateTime now = LocalDateTime.now(clock);
        if (!hold.isActiveAt(now)) {
            throw ApiException.conflict("Tu apartado venció y los lugares se liberaron. Vuelve a elegir.");
        }
        EventSales sales = zone.getEventSales();
        holdService.checkOnSale(sales, now);

        PaymentMethod method = methods.findByCodeAndActiveTrue(r.paymentMethod())
                .orElseThrow(() -> new FieldException("paymentMethod", "Ese método de pago no está disponible."));
        Card card = null;
        if (SandboxGateway.CARD.equals(method.getCode())) {
            if (r.card() == null) throw new FieldException("card.number", "Escribe los datos de la tarjeta.");
            card = new Card(r.card().number(), r.card().holder(), Integer.parseInt(r.card().expMonth()),
                    2000 + Integer.parseInt(r.card().expYear()), r.card().cvv());
        }

        FeeConfig fee = fees.currentConfig();
        BigDecimal subtotal = FeeCalculator.money(zone.getPrice().multiply(BigDecimal.valueOf(hold.getQuantity())));
        BigDecimal serviceFee = FeeCalculator.ticketFee(zone.getPrice(), hold.getQuantity(),
                fee.getTicketFeePercent(), fee.getTicketFeeFixed());
        BigDecimal total = subtotal.add(serviceFee);

        ChargeResult charge = gateway.charge(new ChargeRequest(method.getCode(), total, card,
                "RingPass orden de " + hold.getQuantity() + " boletos"));
        Payment p = new Payment();
        p.setIdempotencyKey(r.idempotencyKey());
        p.setUser(users.getReferenceById(userId));
        p.setMethod(method);
        p.setAmount(total);
        p.setLast4(charge.last4());
        p.setBrand(charge.brand());
        p.setProviderRef(charge.providerRef());
        if (!charge.approved()) {
            p.setStatus("DECLINED");
            p.setDeclineReason(charge.declineReason());
            recorder.saveDeclined(p);
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, charge.declineReason());
        }
        p.setStatus("APPROVED");
        payments.save(p);

        Order o = new Order();
        o.setUser(p.getUser());
        o.setEventSales(sales);
        o.setZone(zone);
        o.setHold(hold);
        o.setQuantity(hold.getQuantity());
        o.setUnitPrice(zone.getPrice());
        o.setSubtotal(subtotal);
        o.setServiceFee(serviceFee);
        o.setTotal(total);
        o.setFeeConfig(fee);
        o.setPayment(p);
        orders.save(o);

        zone.setSold(zone.getSold() + hold.getQuantity());
        hold.setStatus(HoldStatus.CONVERTED);
        tickets.issue(o);
        return view(o, event(sales));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> mine(Long userId) {
        List<Order> list = orders.findMine(userId);
        Map<Long, RmEvent> events = rmEvents.findAllByIdIn(list.stream().map(o -> o.getEventSales().getEventId()).toList())
                .stream().collect(Collectors.toMap(RmEvent::getId, Function.identity()));
        return list.stream().map(o -> view(o, events.get(o.getEventSales().getEventId()))).toList();
    }

    private RmEvent event(EventSales s) {
        return rmEvents.findById(s.getEventId()).orElse(null);
    }

    static OrderDto view(Order o, RmEvent e) {
        Payment p = o.getPayment();
        return new OrderDto(o.getId(), o.getEventSales().getEventId(), e == null ? "Evento" : e.getName(),
                e == null ? null : e.getEventDate(), o.getEventSales().getVenue().getName(),
                o.getZone().getZoneType().getName(), o.getQuantity(), o.getUnitPrice(), o.getSubtotal(),
                o.getServiceFee(), o.getTotal(), o.getStatus(), p.getMethod().getName(), p.getLast4(),
                p.getProviderRef(), o.getCreatedAt());
    }
}
