package com.ringpass.web;

import com.ringpass.dto.OrderDtos.CheckoutRequest;
import com.ringpass.dto.OrderDtos.OrderDto;
import com.ringpass.dto.OrderDtos.PaymentMethodOption;
import com.ringpass.security.CurrentUser;
import com.ringpass.security.Roles;
import com.ringpass.dto.TicketDtos.TicketDto;
import com.ringpass.service.CheckoutService;
import com.ringpass.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Pago de apartados y órdenes del aficionado. */
@RestController
@RequestMapping("/api")
@PreAuthorize(Roles.FAN)
@RequiredArgsConstructor
public class OrderController {
    private final CheckoutService checkout;
    private final TicketService tickets;

    @GetMapping("/payment-methods")
    public List<PaymentMethodOption> methods() { return checkout.methods(); }

    @PostMapping("/holds/{holdId}/checkout") @ResponseStatus(HttpStatus.CREATED)
    public OrderDto pay(@PathVariable Long holdId, @Valid @RequestBody CheckoutRequest r) {
        return checkout.checkout(CurrentUser.get().id(), holdId, r);
    }

    @GetMapping("/tickets/mine")
    public List<TicketDto> myTickets() { return tickets.mine(CurrentUser.get().id()); }

    @GetMapping("/orders/mine")
    public List<OrderDto> mine() { return checkout.mine(CurrentUser.get().id()); }
}
