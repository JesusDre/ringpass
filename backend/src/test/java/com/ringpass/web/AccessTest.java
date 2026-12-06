package com.ringpass.web;

import com.ringpass.support.Scenario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccessTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    Scenario sc;
    long zone;

    @BeforeEach
    void setUp() throws Exception {
        sc = new Scenario(mvc, json, jdbc);
        zone = sc.eventOnSale(500, new Object[]{"General", "300", 100}).get(0);
    }

    Map<String, Object> req(String qr) { return Map.of("eventId", sc.eventId, "qr", qr); }

    @Test
    void validoLuegoYaUsado() throws Exception {
        String staff = sc.staff(true);
        List<String> qrs = sc.buy(sc.fan(), zone, 2);

        sc.call(staff, get("/api/staff/events"), null).andExpect(jsonPath("$[0].eventId").value((int) sc.eventId))
                .andExpect(jsonPath("$[0].sold").value(2)).andExpect(jsonPath("$[0].used").value(0));

        sc.call(staff, post("/api/staff/validate"), req(qrs.get(0))).andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("VALID"))
                .andExpect(jsonPath("$.zoneName").value("General"))
                .andExpect(jsonPath("$.ofTotal").value(2));
        sc.call(staff, post("/api/staff/validate"), req(qrs.get(0)))
                .andExpect(jsonPath("$.result").value("ALREADY_USED"))
                .andExpect(jsonPath("$.usedAt").exists());
        sc.call(staff, post("/api/staff/validate"), req(qrs.get(1))).andExpect(jsonPath("$.result").value("VALID"));
        sc.call(staff, get("/api/staff/events"), null).andExpect(jsonPath("$[0].used").value(2));
    }

    @Test
    void invalidos() throws Exception {
        String staff = sc.staff(true);
        String qr = sc.buy(sc.fan(), zone, 1).get(0);
        sc.call(staff, post("/api/staff/validate"), req("RP1.1.abc.xyz")).andExpect(jsonPath("$.result").value("INVALID"))
                .andExpect(jsonPath("$.message").value("Código no válido o alterado."));
        sc.call(staff, post("/api/staff/validate"), req(qr.substring(0, qr.length() - 2) + "zz"))
                .andExpect(jsonPath("$.result").value("INVALID"));
        sc.call(staff, post("/api/staff/validate"), Map.of("eventId", 999999L, "qr", qr))
                .andExpect(jsonPath("$.message").value("Este boleto es de otro evento."));
        jdbc.update("UPDATE event_sales SET sales_status = 'CANCELLED' WHERE event_id = ?", sc.eventId);
        sc.call(staff, post("/api/staff/validate"), req(qr)).andExpect(jsonPath("$.result").value("INVALID"));
    }

    @Test
    void soloTaquillerosAsignados() throws Exception {
        String noAsignado = sc.staff(false);
        String qr = sc.buy(sc.fan(), zone, 1).get(0);
        sc.call(noAsignado, post("/api/staff/validate"), req(qr))
                .andExpect(jsonPath("$.message").value("No estás asignado a este evento."));
        sc.call(noAsignado, get("/api/staff/events"), null).andExpect(jsonPath("$.length()").value(0));
        sc.call(sc.fan(), post("/api/staff/validate"), req(qr)).andExpect(status().isForbidden());
        sc.call(sc.organizer, post("/api/staff/validate"), req(qr)).andExpect(status().isForbidden());
    }
}
