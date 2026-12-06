package com.ringpass.service;

import com.ringpass.model.EventSales;
import com.ringpass.model.HoldStatus;
import com.ringpass.model.Order;
import com.ringpass.repository.HoldRepository;
import com.ringpass.repository.OrderRepository;
import com.ringpass.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Al cancelarse un evento (RF-41): reembolsa en la pasarela cada orden pagada, marca la orden como
 * reembolsada, cancela sus boletos (ya no sirven para entrar) y libera los apartados activos.
 * Las donaciones NO se reembolsan: siguen a nombre del peleador (RF-42).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundService {
    private final OrderRepository orders;
    private final TicketRepository tickets;
    private final HoldRepository holds;
    private final PaymentService payments;

    /** Debe correr dentro de la transacción que cancela la venta. Devuelve cuántas órdenes reembolsó. */
    public int refundAll(EventSales sales) {
        int n = 0;
        for (Order o : orders.findPaidBySales(sales.getId())) {
            if (!payments.refund(o.getPayment())) {
                log.error("No se pudo reembolsar la orden {} (pago {})", o.getId(), o.getPayment().getProviderRef());
                continue;
            }
            o.setStatus("REFUNDED");
            tickets.findAllByOrderId(o.getId()).forEach(t -> t.setStatus("CANCELLED"));
            o.getZone().setSold(Math.max(0, o.getZone().getSold() - o.getQuantity()));
            n++;
        }
        holds.activeForSales(sales.getId()).forEach(h -> h.setStatus(HoldStatus.RELEASED));
        return n;
    }
}
