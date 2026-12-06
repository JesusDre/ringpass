package com.ringpass.web;

import com.ringpass.support.RingMatchFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SalesConfigTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    String admin, org, otherOrg;
    long orgId, eventId, general, ringside;
    LocalDateTime eventDate = LocalDateTime.now().plusDays(20).truncatedTo(ChronoUnit.MINUTES);

    static String uid() { return UUID.randomUUID().toString().substring(0, 8); }

    JsonNode body(ResultActions r) throws Exception { return json.readTree(r.andReturn().getResponse().getContentAsString()); }

    ResultActions call(String token, MockHttpServletRequestBuilder req, Object b) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (b != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(b));
        return mvc.perform(req);
    }

    String login(String email, String pass) throws Exception {
        return body(call(null, post("/api/auth/login"), Map.of("email", email, "password", pass))).get("token").asText();
    }

    /** Organizador con contraseña definitiva; devuelve [token, id]. */
    String[] newOrganizer() throws Exception {
        String mail = "org-" + uid() + "@ringpass.test";
        JsonNode c = body(call(admin, post("/api/admin/organizers"),
                Map.of("firstName", "Olga", "lastName", "Ríos", "email", mail, "phone", "7771112233")));
        String temp = c.get("temporaryPassword").asText();
        String t = body(call(login(mail, temp), put("/api/me/password"),
                Map.of("currentPassword", temp, "newPassword", "Organiza123!"))).get("token").asText();
        return new String[]{t, c.get("account").get("id").asText()};
    }

    @BeforeEach
    void setUp() throws Exception {
        admin = login("admin@ringpass.local", "Admin123!");
        String[] o = newOrganizer();
        org = o[0];
        orgId = Long.parseLong(o[1]);
        otherOrg = newOrganizer()[0];
        long venue = body(call(admin, post("/api/admin/venues"), Map.of("name", "Arena " + uid(), "address", "Centro",
                "city", "Cuernavaca", "state", "Morelos", "maxCapacity", 500))).get("id").asLong();
        eventId = new RingMatchFixture(jdbc).event("Copa " + uid(), eventDate, "PUBLISHED");
        call(admin, post("/api/admin/event-sales"), Map.of("eventId", eventId, "organizerId", orgId, "venueId", venue))
                .andExpect(status().isCreated());
        general = jdbc.queryForObject("SELECT id FROM zone_types WHERE name = 'General'", Long.class);
        ringside = jdbc.queryForObject("SELECT id FROM zone_types WHERE name = 'Ring side'", Long.class);
    }

    String url(String suffix) { return "/api/organizer/events/" + eventId + suffix; }

    Map<String, Object> zone(long type, String price, int capacity) {
        return Map.of("zoneTypeId", type, "price", price, "capacity", capacity);
    }

    @Test
    void configuraZonasVentanaYPublica() throws Exception {
        call(org, get(url("/sales")), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.venueCapacity").value(500))
                .andExpect(jsonPath("$.missingToPublish.length()").value(2));

        call(org, patch(url("/status")), Map.of("action", "PUBLISH")).andExpect(status().isConflict());

        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "250", 400), zone(ringside, "900.50", 50))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones[0].name").value("Ring side"))
                .andExpect(jsonPath("$.zones[0].price").value(900.5));
        call(org, put(url("/settings")), Map.of("salesEnd", eventDate.minusHours(2).toString(), "maxPerOrder", 4))
                .andExpect(status().isOk()).andExpect(jsonPath("$.maxPerOrder").value(4))
                .andExpect(jsonPath("$.missingToPublish.length()").value(0));

        call(org, patch(url("/status")), Map.of("action", "PUBLISH")).andExpect(jsonPath("$.status").value("ON_SALE"));
        mvc.perform(get("/api/events/" + eventId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.zones.length()").value(2));

        call(org, patch(url("/status")), Map.of("action", "PAUSE")).andExpect(jsonPath("$.status").value("PAUSED"));
        call(org, patch(url("/status")), Map.of("action", "RESUME")).andExpect(jsonPath("$.status").value("ON_SALE"));
    }

    @Test
    void reglasDeZonas() throws Exception {
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "250", 400), zone(ringside, "900", 150))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.zones").value("La suma de aforos (550) supera el aforo del recinto (500)."));
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "250", 10), zone(general, "300", 10))))
                .andExpect(jsonPath("$.fields['zones[1].zoneTypeId']").value("Ese tipo de zona está repetido."));
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "0", 10))))
                .andExpect(jsonPath("$.fields['zones[0].price']").value("El precio mínimo es $1"));

        // Con boletos vendidos no se baja el aforo de esa cantidad ni se quita la zona
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "250", 100)))).andExpect(status().isOk());
        jdbc.update("UPDATE event_zones SET sold = 30 WHERE zone_type_id = ? AND event_sales_id = "
                + "(SELECT id FROM event_sales WHERE event_id = ?)", general, eventId);
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "250", 20))))
                .andExpect(jsonPath("$.fields['zones[0].capacity']").value("Ya se vendieron 30 lugares; el aforo no puede ser menor."));
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(ringside, "900", 20))))
                .andExpect(jsonPath("$.fields.zones").value("No puedes quitar la zona General: ya tiene boletos vendidos."));
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "300", 30)))).andExpect(status().isOk())
                .andExpect(jsonPath("$.zones[0].sold").value(30));
    }

    @Test
    void reglasDeVentana() throws Exception {
        call(org, put(url("/settings")), Map.of("salesEnd", eventDate.plusHours(1).toString(), "maxPerOrder", 4))
                .andExpect(jsonPath("$.fields.salesEnd").value("La venta debe terminar antes de que empiece el evento."));
        call(org, put(url("/settings")), Map.of("salesStart", eventDate.minusDays(1).toString(),
                        "salesEnd", eventDate.minusDays(2).toString(), "maxPerOrder", 4))
                .andExpect(jsonPath("$.fields.salesStart").value("El inicio debe ser antes del fin de la venta."));
        call(org, put(url("/settings")), Map.of("salesEnd", eventDate.minusDays(1).toString(), "maxPerOrder", 11))
                .andExpect(jsonPath("$.fields.maxPerOrder").value("Máximo 10 boletos"));
    }

    @Test
    void asignaSoloASusTaquilleros() throws Exception {
        long mio = body(call(org, post("/api/organizer/staff"), Map.of("firstName", "Tomás", "lastName", "García",
                "email", "t-" + uid() + "@ringpass.test", "phone", "7770000000"))).get("account").get("id").asLong();
        long ajeno = body(call(otherOrg, post("/api/organizer/staff"), Map.of("firstName", "Ana", "lastName", "Ajena",
                "email", "a-" + uid() + "@ringpass.test", "phone", "7770000000"))).get("account").get("id").asLong();

        call(org, put(url("/staff")), Map.of("staffIds", List.of(ajeno))).andExpect(status().isBadRequest());
        call(org, put(url("/staff")), Map.of("staffIds", List.of(mio))).andExpect(status().isOk())
                .andExpect(jsonPath("$.staff[0].assigned").value(true));
    }

    @Test
    void soloElOrganizadorAsignado() throws Exception {
        call(otherOrg, get(url("/sales")), null).andExpect(status().isNotFound());
        call(otherOrg, put(url("/zones")), Map.of("zones", List.of())).andExpect(status().isNotFound());
        call(admin, get(url("/sales")), null).andExpect(status().isForbidden());
    }

    @Test
    void canceladoNoSeModifica() throws Exception {
        jdbc.update("UPDATE event_sales SET sales_status = 'CANCELLED' WHERE event_id = ?", eventId);
        call(org, put(url("/zones")), Map.of("zones", List.of(zone(general, "250", 10))))
                .andExpect(status().isConflict());
    }
}
