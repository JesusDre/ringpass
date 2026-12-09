package com.ringpass.payment;

import java.math.BigDecimal;

/** Pasarela de pagos. En RingPass solo existe la implementación sandbox (sin cobros reales). */
public interface PaymentGateway {

    /** Datos de tarjeta: viven solo en memoria durante el cobro; nunca se guardan ni se registran en logs. */
    record Card(String number, String holder, int expMonth, int expYear, String cvv) {
        @Override
        public String toString() { return "Card[****]"; }
    }

    record ChargeRequest(String methodCode, BigDecimal amount, Card card, String description) {}

    record ChargeResult(boolean approved, String providerRef, String last4, String brand, String declineReason) {}

    ChargeResult charge(ChargeRequest request);

    /** Reembolso total de un cargo aprobado. */
    boolean refund(String providerRef, BigDecimal amount);
}
