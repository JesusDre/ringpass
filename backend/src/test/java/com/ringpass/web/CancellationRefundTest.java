package com.ringpass.web;

import com.ringpass.service.EventSalesService;
import com.ringpass.support.Scenario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CancellationRefundTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired EventSalesService eventSales;

    @Test
    void cancelarEnRingMatchReembolsaYCancelaBoletosPeroNoDonaciones() throws Exception {
        Scenario sc = new Scenario(mvc, json, jdbc);
        long zone = sc.eventOnSale(500, new Object[]{"General", "300", 100}).get(0);
        long red = sc.rm.boxer("Luis", "Hernández");
        sc.rm.bout(sc.eventId, red, sc.rm.boxer("Diego", "Ramírez"), 1);
        String fan = sc.fan();
        String qr = sc.buy(fan, zone, 2).get(0);
        long pendingHold = sc.hold(sc.fan(), zone, 1);
        sc.call(fan, post("/api/donations"), Map.of("eventId", sc.eventId, "boxerId", red, "amount", "100", "anonymous", false,
                "paymentMethod", "TRANSFER_SIM", "idempotencyKey", UUID.randomUUID().toString())).andExpect(status().isCreated());

        sc.rm.setStatus(sc.eventId, "CANCELLED");
        assertThat(eventSales.suspendCancelledEvents()).isGreaterThanOrEqualTo(1);

        sc.call(fan, get("/api/orders/mine"), null).andExpect(jsonPath("$[0].status").value("REFUNDED"));
        sc.call(fan, get("/api/tickets/mine"), null)
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].qr").doesNotExist());
        assertThat(jdbc.queryForObject("SELECT p.status FROM payments p JOIN orders o ON o.payment_id = p.id "
                + "WHERE o.event_sales_id = (SELECT id FROM event_sales WHERE event_id = ?)", String.class, sc.eventId)).isEqualTo("REFUNDED");
        assertThat(jdbc.queryForObject("SELECT sold FROM event_zones WHERE id = ?", Integer.class, zone)).isZero();
        assertThat(jdbc.queryForObject("SELECT status FROM holds WHERE id = ?", String.class, pendingHold)).isEqualTo("RELEASED");
        // La donación se conserva
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM donations WHERE boxer_id = ?", Integer.class, red)).isEqualTo(1);

        // Taquilla: el boleto ya no sirve
        String staff = sc.staff(true);
        sc.call(staff, post("/api/staff/validate"), Map.of("eventId", sc.eventId, "qr", qr))
                .andExpect(jsonPath("$.result").value("INVALID"));
    }

    @Test
    void peleadorQueSaleDeLaCarteleraConservaSusDonaciones() throws Exception {
        Scenario sc = new Scenario(mvc, json, jdbc);
        sc.eventOnSale(500, new Object[]{"General", "300", 100});
        long red = sc.rm.boxer("Ana", "Roja");
        long bout = sc.rm.bout(sc.eventId, red, sc.rm.boxer("Bea", "Azul"), 1);
        sc.call(sc.fan(), post("/api/donations"), Map.of("eventId", sc.eventId, "boxerId", red, "amount", "50",
                "anonymous", true, "paymentMethod", "TRANSFER_SIM", "idempotencyKey", UUID.randomUUID().toString()));
        jdbc.update("DELETE FROM rm_bouts WHERE id = ?", bout);   // RingMatch quita la pelea

        mvc.perform(get("/api/events/" + sc.eventId + "/donations"))
                .andExpect(jsonPath("$.fighters[?(@.boxerId == " + red + ")].onCard").value(hasItem(false)))
                .andExpect(jsonPath("$.fighters[?(@.boxerId == " + red + ")].boxerName").value(hasItem("Ana Roja")));
    }
}
