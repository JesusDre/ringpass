package com.ringpass.web;

import com.ringpass.support.MutableClock;
import com.ringpass.support.Scenario;
import com.ringpass.support.TestClockConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
class CheckoutTest {
    static final String OK_CARD = "4242 4242 4242 4242";
    static final String DECLINED_CARD = "4111111111111111";

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired MutableClock clock;
    Scenario sc;
    long zone;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(Instant.now());
        sc = new Scenario(mvc, json, jdbc);
        zone = sc.eventOnSale(500, new Object[]{"General", "350", 100}).get(0);
    }

    Map<String, Object> card(String number) {
        Map<String, Object> m = new HashMap<>();
        m.put("paymentMethod", "CARD_SANDBOX");
        m.put("card", Map.of("number", number, "holder", "Ana López", "expMonth", "12", "expYear", "30", "cvv", "123"));
        m.put("idempotencyKey", UUID.randomUUID().toString());
        return m;
    }

    @Test
    void pagoAprobadoCreaLaOrdenYSumaVendidos() throws Exception {
        String fan = sc.fan();
        long hold = sc.hold(fan, zone, 2);
        // 700 × 8 % = 56 + 2 × $10 = 76 de cargo (configuración inicial)
        sc.call(fan, post("/api/holds/" + hold + "/checkout"), card(OK_CARD)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.subtotal").value(700.0))
                .andExpect(jsonPath("$.serviceFee").value(76.0))
                .andExpect(jsonPath("$.total").value(776.0))
                .andExpect(jsonPath("$.cardLast4").value("4242"));

        assertThat(jdbc.queryForObject("SELECT sold FROM event_zones WHERE id = ?", Integer.class, zone)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT status FROM holds WHERE id = ?", String.class, hold)).isEqualTo("CONVERTED");
        sc.call(fan, get("/api/orders/mine"), null).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/events/" + sc.eventId)).andExpect(jsonPath("$.zones[0].available").value(98));
    }

    @Test
    void rechazadaConservaElApartadoYSeRegistra() throws Exception {
        String fan = sc.fan();
        long hold = sc.hold(fan, zone, 1);
        sc.call(fan, post("/api/holds/" + hold + "/checkout"), card(DECLINED_CARD)).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.message").value("El banco rechazó la tarjeta. Prueba con otra."));
        assertThat(jdbc.queryForObject("SELECT status FROM holds WHERE id = ?", String.class, hold)).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM payments WHERE status = 'DECLINED' AND last4 = '1111'", Integer.class))
                .isGreaterThanOrEqualTo(1);
        // Reintenta con otra tarjeta
        sc.call(fan, post("/api/holds/" + hold + "/checkout"), card(OK_CARD)).andExpect(status().isCreated());
    }

    @Test
    void pagarDosVecesNoCobraDosVeces() throws Exception {
        String fan = sc.fan();
        long hold = sc.hold(fan, zone, 1);
        long a = sc.body(sc.call(fan, post("/api/holds/" + hold + "/checkout"), card(OK_CARD))).get("id").asLong();
        long b = sc.body(sc.call(fan, post("/api/holds/" + hold + "/checkout"), card(OK_CARD))).get("id").asLong();
        assertThat(b).isEqualTo(a);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE hold_id = ?", Integer.class, hold)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT sold FROM event_zones WHERE id = ?", Integer.class, zone)).isEqualTo(1);
    }

    @Test
    void apartadoVencidoNoSePaga() throws Exception {
        String fan = sc.fan();
        long hold = sc.hold(fan, zone, 1);
        clock.advance(Duration.ofMinutes(11));
        String token = sc.login(jdbc.queryForObject("SELECT email FROM users WHERE id = (SELECT user_id FROM holds WHERE id = ?)",
                String.class, hold), Scenario.FAN_PASS);
        sc.call(token, post("/api/holds/" + hold + "/checkout"), card(OK_CARD)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Tu apartado venció y los lugares se liberaron. Vuelve a elegir."));
    }

    @Test
    void transferenciaSimuladaYMetodosDisponibles() throws Exception {
        String fan = sc.fan();
        sc.call(fan, get("/api/payment-methods"), null).andExpect(jsonPath("$.length()").value(2));
        long hold = sc.hold(fan, zone, 1);
        sc.call(fan, post("/api/holds/" + hold + "/checkout"),
                Map.of("paymentMethod", "TRANSFER_SIM", "idempotencyKey", UUID.randomUUID().toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.paymentMethod").value("Transferencia simulada"));
        sc.call(fan, post("/api/holds/" + sc.hold(fan, zone, 1) + "/checkout"),
                Map.of("paymentMethod", "CASH_BOX", "idempotencyKey", UUID.randomUUID().toString()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.paymentMethod").exists());
    }

    @Test
    void nuncaSeGuardaElNumeroCompleto() throws Exception {
        String fan = sc.fan();
        sc.call(fan, post("/api/holds/" + sc.hold(fan, zone, 1) + "/checkout"), card(OK_CARD));
        String dump = jdbc.queryForList("SELECT * FROM payments").toString();
        assertThat(dump).doesNotContain("4242424242424242").doesNotContain("4242 4242");
    }

    @Test
    void elApartadoAjenoNoSePaga() throws Exception {
        long hold = sc.hold(sc.fan(), zone, 1);
        sc.call(sc.fan(), post("/api/holds/" + hold + "/checkout"), card(OK_CARD)).andExpect(status().isNotFound());
    }
}
