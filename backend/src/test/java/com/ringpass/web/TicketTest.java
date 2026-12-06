package com.ringpass.web;

import com.ringpass.security.QrSigner;
import com.ringpass.support.Scenario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TicketTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired QrSigner signer;

    @Test
    void unBoletoPorLugarConQrFirmadoYSoloParaSuDueno() throws Exception {
        Scenario sc = new Scenario(mvc, json, jdbc);
        long zone = sc.eventOnSale(500, new Object[]{"Preferente", "450", 50}).get(0);
        String fan = sc.fan();
        long hold = sc.hold(fan, zone, 3);
        sc.call(fan, post("/api/holds/" + hold + "/checkout"), Map.of("paymentMethod", "TRANSFER_SIM",
                "idempotencyKey", UUID.randomUUID().toString()));

        JsonNode tickets = sc.body(sc.call(fan, get("/api/tickets/mine"), null)
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].zoneName").value("Preferente"))
                .andExpect(jsonPath("$[0].status").value("VALID"))
                .andExpect(jsonPath("$[2].seq").value(3))
                .andExpect(jsonPath("$[2].ofTotal").value(3)));
        for (JsonNode t : tickets) {
            assertThat(signer.verify(t.get("qr").asText())).hasValueSatisfying(p -> assertThat(p.ticketId()).isEqualTo(t.get("id").asLong()));
        }
        assertThat(tickets.get(0).get("qr").asText()).isNotEqualTo(tickets.get(1).get("qr").asText());

        sc.call(sc.fan(), get("/api/tickets/mine"), null).andExpect(jsonPath("$.length()").value(0));
    }
}
