package com.ringpass.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cálculo de cargos con BigDecimal y redondeo a centavos (HALF_UP).
 * El frontend usa la misma fórmula para la vista previa (utils/fees.js).
 */
public final class FeeCalculator {
    private FeeCalculator() {}

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** Cargo de boletos = subtotal × % + fijo × cantidad. */
    public static BigDecimal ticketFee(BigDecimal unitPrice, int quantity, BigDecimal percent, BigDecimal fixedPerTicket) {
        if (quantity <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal pct = subtotal.multiply(percent).divide(HUNDRED, 10, RoundingMode.HALF_UP);
        BigDecimal fixed = fixedPerTicket.multiply(BigDecimal.valueOf(quantity));
        return money(pct.add(fixed));
    }

    /** Comisión de plataforma sobre una donación = monto × %. */
    public static BigDecimal donationFee(BigDecimal amount, BigDecimal percent) {
        return money(amount.multiply(percent).divide(HUNDRED, 10, RoundingMode.HALF_UP));
    }

    public static BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
