package com.ringpass.service;

import com.ringpass.model.Order;
import com.ringpass.model.Ticket;
import com.ringpass.repository.TicketRepository;
import com.ringpass.security.QrSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Emite un boleto por lugar de una orden pagada (RF-25). */
@Component
@RequiredArgsConstructor
public class TicketIssuer {
    private final TicketRepository tickets;

    public void issue(Order order) {
        for (int i = 1; i <= order.getQuantity(); i++) {
            Ticket t = new Ticket();
            t.setOrder(order);
            t.setZone(order.getZone());
            t.setSeq(i);
            t.setCode(QrSigner.newCode());
            tickets.save(t);
        }
    }
}
