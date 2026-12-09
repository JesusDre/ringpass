package com.ringpass.payment;

import com.ringpass.payment.PaymentGateway.Card;
import com.ringpass.payment.PaymentGateway.ChargeRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

class SandboxGatewayTest {
    final SandboxGateway g = new SandboxGateway(Clock.systemDefaultZone());

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "4242424242424242, true,  VISA",
            "4111111111111111, false, VISA",
            "5555555555554444, true,  MASTERCARD",
            "4242424242424241, false, ",
            "1234,             false, ",
    })
    void reglasDeTarjeta(String number, boolean approved, String brand) {
        var r = g.charge(new ChargeRequest("CARD_SANDBOX", BigDecimal.TEN, new Card(number, "Ana", 12, 2099, "123"), "x"));
        assertThat(r.approved()).isEqualTo(approved);
        if (brand != null) assertThat(r.brand()).isEqualTo(brand);
        assertThat(r.providerRef()).startsWith("SBX-");
    }

    @Test
    void vencida() {
        var r = g.charge(new ChargeRequest("CARD_SANDBOX", BigDecimal.TEN, new Card("4242424242424242", "Ana", 1, 2020, "123"), "x"));
        assertThat(r.approved()).isFalse();
        assertThat(r.declineReason()).isEqualTo("La tarjeta está vencida.");
    }

    @Test
    void laTarjetaNoSeImprime() {
        assertThat(new Card("4242424242424242", "Ana", 1, 2030, "123").toString()).doesNotContain("4242").doesNotContain("123");
    }
}
