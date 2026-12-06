package com.ringpass.web;

import com.ringpass.support.Scenario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;

    @Test
    void reporteDelOrganizadorYTableroConCsv() throws Exception {
        Scenario sc = new Scenario(mvc, json, jdbc);
        var zones = sc.eventOnSale(500, new Object[]{"Ring side", "900", 20}, new Object[]{"General", "300", 100});
        long red = sc.rm.boxer("Luis", "Hernández");
        sc.rm.bout(sc.eventId, red, sc.rm.boxer("Diego", "Ramírez"), 1);
        String fan = sc.fan();
        String qr = sc.buy(fan, zones.get(1), 3).get(0);
        sc.buy(fan, zones.get(0), 1);
        sc.call(fan, post("/api/donations"), Map.of("eventId", sc.eventId, "boxerId", red, "amount", "150",
                "anonymous", false, "paymentMethod", "TRANSFER_SIM", "idempotencyKey", UUID.randomUUID().toString()));
        String staff = sc.staff(true);
        sc.call(staff, post("/api/staff/validate"), Map.of("eventId", sc.eventId, "qr", qr));

        String base = "/api/organizer/events/" + sc.eventId;
        sc.call(sc.organizer, get(base + "/report"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketsSold").value(4))
                .andExpect(jsonPath("$.accesses").value(1))
                .andExpect(jsonPath("$.revenue").value(1800.0))
                .andExpect(jsonPath("$.zones[0].zone").value("Ring side"))
                .andExpect(jsonPath("$.zones[1].sold").value(3))
                .andExpect(jsonPath("$.zones[1].available").value(97))
                .andExpect(jsonPath("$.donations[0].boxerName").value("Luis Hernández"))
                .andExpect(jsonPath("$.donationsTotal").value(150.0));

        byte[] csv = sc.call(sc.organizer, get(base + "/report.csv"), null)
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("reporte-evento-")))
                .andReturn().getResponse().getContentAsByteArray();
        String text = new String(csv, StandardCharsets.UTF_8);
        assertThat(text).startsWith("﻿").contains("\"Ring side\"").contains("\"Luis Hernández\"");

        sc.call(sc.admin, get("/api/admin/dashboard"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketsSold").isNumber())
                .andExpect(jsonPath("$.events[?(@.eventId == " + sc.eventId + ")].ticketsSold").value(org.hamcrest.Matchers.hasItem(4)));
        sc.call(sc.admin, get("/api/admin/dashboard/events.csv"), null).andExpect(status().isOk());

        // Aislamiento
        sc.call(sc.fan(), get(base + "/report"), null).andExpect(status().isForbidden());
        sc.call(sc.organizer, get("/api/admin/dashboard"), null).andExpect(status().isForbidden());
    }

    @Test
    void csvEscapaFormulas() {
        String line = com.ringpass.service.ReportServiceCsvAccess.csv("=1+1", "a\"b", 5);
        assertThat(line).isEqualTo("\"'=1+1\",\"a\"\"b\",\"5\"\n");
    }
}
