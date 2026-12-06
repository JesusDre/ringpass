package com.ringpass.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeeCalculatorTest {
    static BigDecimal d(String s) { return new BigDecimal(s); }

    @ParameterizedTest(name = "{1} × ${0} con {2}% + ${3} = ${4}")
    @CsvSource({
            // precio, cantidad, %,    fijo,  esperado
            "350.00,   2,        8,    10,    76.00",   // 700×8% = 56 + 20
            "250.00,   1,        0,    0,     0.00",
            "199.99,   3,        7.5,  0,     45.00",   // 599.97×7.5% = 44.99775 -> 45.00
            "100.00,   1,        0.5,  0,     0.50",
            "333.33,   1,        10,   0,     33.33",   // 33.333 -> 33.33
            "0.10,     1,        5,    0,     0.01",    // 0.005 -> 0.01 (HALF_UP)
            "500.00,   10,       30,   200,   3500.00",
    })
    void cargoDeBoletos(String price, int qty, String pct, String fixed, String expected) {
        BigDecimal fee = FeeCalculator.ticketFee(d(price), qty, d(pct), d(fixed));
        assertThat(fee).isEqualByComparingTo(expected);
        assertThat(fee.scale()).isEqualTo(2);
    }

    @ParameterizedTest(name = "${0} con {1}% = ${2}")
    @CsvSource({ "100.00, 0, 0.00", "100.00, 5, 5.00", "55.55, 3, 1.67", "20.00, 2.5, 0.50" })
    void comisionDeDonaciones(String amount, String pct, String expected) {
        assertThat(FeeCalculator.donationFee(d(amount), d(pct))).isEqualByComparingTo(expected);
    }

    @Test
    void cantidadInvalida() {
        assertThatThrownBy(() -> FeeCalculator.ticketFee(d("10"), 0, d("5"), d("0")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
