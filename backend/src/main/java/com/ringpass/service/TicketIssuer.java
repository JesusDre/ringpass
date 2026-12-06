package com.ringpass.service;

import com.ringpass.model.Order;
import org.springframework.stereotype.Component;

/** Emite los boletos de una orden pagada (con su QR firmado en #18). */
@Component
public class TicketIssuer {
    public void issue(Order order) {
        // Se implementa en #18 (boletos con QR firmado).
    }
}
