package com.ringpass.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Pasarela simulada (RN-13): tarjetas válidas (Luhn) que terminan en número PAR se aprueban y las que
 * terminan en IMPAR se rechazan. La transferencia simulada siempre se aprueba. No hay cobros reales.
 */
@Component
public class SandboxGateway implements PaymentGateway {
    public static final String CARD = "CARD_SANDBOX";
    public static final String TRANSFER = "TRANSFER_SIM";
    private final Clock clock;

    public SandboxGateway(Clock clock) {
        this.clock = clock;
    }

    @Override
    public ChargeResult charge(ChargeRequest r) {
        String ref = "SBX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        if (TRANSFER.equals(r.methodCode())) {
            return new ChargeResult(true, ref, null, "TRANSFERENCIA", null);
        }
        if (!CARD.equals(r.methodCode())) {
            return new ChargeResult(false, ref, null, null, "Ese método de pago no está disponible en línea.");
        }
        Card c = r.card();
        String digits = c == null || c.number() == null ? "" : c.number().replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}") || !luhn(digits)) {
            return new ChargeResult(false, ref, null, null, "El número de tarjeta no es válido.");
        }
        String last4 = digits.substring(digits.length() - 4);
        String brand = brand(digits);
        if (c.cvv() == null || !c.cvv().matches("\\d{3,4}")) {
            return new ChargeResult(false, ref, last4, brand, "El código de seguridad no es válido.");
        }
        if (c.expMonth() < 1 || c.expMonth() > 12 || YearMonth.of(c.expYear(), c.expMonth()).isBefore(YearMonth.now(clock))) {
            return new ChargeResult(false, ref, last4, brand, "La tarjeta está vencida.");
        }
        int lastDigit = digits.charAt(digits.length() - 1) - '0';
        if (lastDigit % 2 != 0) {
            return new ChargeResult(false, ref, last4, brand, "El banco rechazó la tarjeta. Prueba con otra.");
        }
        return new ChargeResult(true, ref, last4, brand, null);
    }

    @Override
    public boolean refund(String providerRef, BigDecimal amount) {
        return providerRef != null && providerRef.startsWith("SBX-");
    }

    static boolean luhn(String digits) {
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (dbl) { d *= 2; if (d > 9) d -= 9; }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    static String brand(String d) {
        if (d.startsWith("4")) return "VISA";
        if (d.matches("^5[1-5].*") || d.matches("^2[2-7].*")) return "MASTERCARD";
        if (d.matches("^3[47].*")) return "AMEX";
        return "TARJETA";
    }
}
