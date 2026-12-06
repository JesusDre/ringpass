package com.ringpass.web;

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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Historia completa, solo a través de la API y con cada rol:
 * SuperAdmin habilita la venta → Organizador configura y publica → Aficionado se registra, compra
 * con tarjeta y dona → Taquillero valida en la puerta → reportes y liquidación.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FullFlowTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;

    @Test
    void deLaHabilitacionALaLiquidacion() throws Exception {
        Scenario sc = new Scenario(mvc, json, jdbc);
        String admin = sc.admin;

        // RingMatch publica un evento con una pelea
        LocalDateTime date = LocalDateTime.now().plusDays(15).withSecond(0).withNano(0);
        long eventId = sc.rm.event("Copa Integradora " + Scenario.uid(), date, "PUBLISHED");
        long red = sc.rm.boxer("Valeria", "Torres");
        long blue = sc.rm.boxer("Sofía", "Navarro");
        sc.rm.bout(eventId, red, blue, 1);

        // SuperAdmin: organizador, recinto y habilitación de venta
        JsonNode org = sc.body(sc.call(admin, post("/api/admin/organizers"), Map.of("firstName", "Olga", "lastName", "Ríos",
                "email", "flow-" + Scenario.uid() + "@ringpass.test", "phone", "7771112233")));
        String temp = org.get("temporaryPassword").asText();
        String orgToken = sc.body(sc.call(sc.login(org.get("account").get("email").asText(), temp), put("/api/me/password"),
                Map.of("currentPassword", temp, "newPassword", "Organiza123!"))).get("token").asText();
        long venue = sc.body(sc.call(admin, post("/api/admin/venues"), Map.of("name", "Auditorio " + Scenario.uid(),
                "address", "Centro", "city", "Emiliano Zapata", "state", "Morelos", "maxCapacity", 300))).get("id").asLong();
        sc.call(admin, post("/api/admin/event-sales"), Map.of("eventId", eventId,
                "organizerId", org.get("account").get("id").asLong(), "venueId", venue)).andExpect(status().isCreated());

        // Organizador: zonas, ventana, taquillero y publicación
        long general = jdbc.queryForObject("SELECT id FROM zone_types WHERE name = 'General'", Long.class);
        String base = "/api/organizer/events/" + eventId;
        sc.call(orgToken, put(base + "/zones"), Map.of("zones", List.of(Map.of("zoneTypeId", general, "price", "250", "capacity", 200))))
                .andExpect(status().isOk());
        sc.call(orgToken, put(base + "/settings"), Map.of("salesEnd", date.minusHours(2).toString(), "maxPerOrder", 4))
                .andExpect(status().isOk());
        JsonNode staff = sc.body(sc.call(orgToken, post("/api/organizer/staff"), Map.of("firstName", "Tomás",
                "lastName", "García", "email", "taq-" + Scenario.uid() + "@ringpass.test", "phone", "7770000000")));
        sc.call(orgToken, put(base + "/staff"), Map.of("staffIds", List.of(staff.get("account").get("id").asLong())));
        sc.call(orgToken, patch(base + "/status"), Map.of("action", "PUBLISH")).andExpect(jsonPath("$.status").value("ON_SALE"));

        // Público: aparece en el catálogo sin sesión
        mvc.perform(get("/api/events/" + eventId)).andExpect(jsonPath("$.zones[0].price").value(250.0))
                .andExpect(jsonPath("$.card[0].red.name").value("Valeria Torres"));

        // Aficionado: registro, compra con tarjeta de prueba y donación
        String fan = sc.fan();
        long zoneId = mvc.perform(get("/api/events/" + eventId)).andReturn().getResponse().getContentAsString()
                .transform(s -> { try { return json.readTree(s).get("zones").get(0).get("id").asLong(); } catch (Exception e) { throw new RuntimeException(e); } });
        long hold = sc.hold(fan, zoneId, 2);
        sc.call(fan, post("/api/holds/" + hold + "/checkout"), Map.of("paymentMethod", "CARD_SANDBOX",
                "card", Map.of("number", "4242424242424242", "holder", "Fan Prueba", "expMonth", "12", "expYear", "30", "cvv", "123"),
                "idempotencyKey", UUID.randomUUID().toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(560.0));   // 500 + 8 % + 2 × $10
        JsonNode tickets = sc.body(sc.call(fan, get("/api/tickets/mine"), null));
        sc.call(fan, post("/api/donations"), Map.of("eventId", eventId, "boxerId", red, "amount", "200", "message", "¡Con todo!",
                "anonymous", false, "paymentMethod", "TRANSFER_SIM", "idempotencyKey", UUID.randomUUID().toString()))
                .andExpect(status().isCreated());

        // Taquillero: valida ambos boletos; el segundo intento con el mismo boleto se rechaza
        String staffMail = staff.get("account").get("email").asText();
        String staffTemp = staff.get("temporaryPassword").asText();
        String staffToken = sc.body(sc.call(sc.login(staffMail, staffTemp), put("/api/me/password"),
                Map.of("currentPassword", staffTemp, "newPassword", "Taquilla123!"))).get("token").asText();
        for (JsonNode t : tickets) {
            sc.call(staffToken, post("/api/staff/validate"), Map.of("eventId", eventId, "qr", t.get("qr").asText()))
                    .andExpect(jsonPath("$.result").value("VALID"));
        }
        sc.call(staffToken, post("/api/staff/validate"), Map.of("eventId", eventId, "qr", tickets.get(0).get("qr").asText()))
                .andExpect(jsonPath("$.result").value("ALREADY_USED"));

        // Reportes y liquidación
        sc.call(orgToken, get(base + "/report"), null)
                .andExpect(jsonPath("$.ticketsSold").value(2)).andExpect(jsonPath("$.accesses").value(2))
                .andExpect(jsonPath("$.revenue").value(500.0)).andExpect(jsonPath("$.donationsTotal").value(200.0));
        // Se liquida el neto (donado − comisión vigente) que reporta el sistema
        String pending = null;
        for (JsonNode b : sc.body(sc.call(admin, get("/api/admin/fighters/balances"), null))) {
            if (b.get("boxerId").asLong() == red) pending = b.get("pending").asText();
        }
        sc.call(admin, post("/api/admin/payouts"), Map.of("boxerId", red, "amount", pending, "reference", "SPEI final"))
                .andExpect(status().isCreated());
        sc.call(admin, get("/api/admin/fighters/balances"), null)
                .andExpect(jsonPath("$[?(@.boxerId == " + red + ")].pending").value(hasItem(0.0)));
        mvc.perform(get("/api/events/" + eventId + "/donations")).andExpect(jsonPath("$.messages[0].message").value("¡Con todo!"));
    }
}
