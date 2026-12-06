package com.ringpass.web;

import com.ringpass.service.EventSalesService;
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
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventSalesAdminTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired EventSalesService service;
    RingMatchFixture rm;
    String admin;
    long venueId;

    @BeforeEach
    void setUp() throws Exception {
        rm = new RingMatchFixture(jdbc);
        admin = login("admin@ringpass.local", "Admin123!").get("token").asText();
        venueId = json.readTree(call(admin, post("/api/admin/venues"), Map.of("name", "Arena " + uid(), "address", "Centro",
                "city", "Cuernavaca", "state", "Morelos", "maxCapacity", 500)).andReturn().getResponse()
                .getContentAsString()).get("id").asLong();
    }

    static String uid() { return UUID.randomUUID().toString().substring(0, 8); }

    JsonNode login(String email, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andReturn().getResponse().getContentAsString());
    }

    ResultActions call(String token, MockHttpServletRequestBuilder req, Object body) throws Exception {
        req.header("Authorization", "Bearer " + token);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req);
    }

    /** Organizador con contraseña definitiva: devuelve {id, token}. */
    long[] organizer(String[] tokenOut) throws Exception {
        String mail = "org-" + uid() + "@ringpass.test";
        JsonNode c = json.readTree(call(admin, post("/api/admin/organizers"), Map.of("firstName", "Olga",
                "lastName", "Ríos", "email", mail, "phone", "7771112233")).andReturn().getResponse().getContentAsString());
        String temp = c.get("temporaryPassword").asText();
        String t = login(mail, temp).get("token").asText();
        t = json.readTree(call(t, put("/api/me/password"), Map.of("currentPassword", temp, "newPassword", "Organiza123!"))
                .andReturn().getResponse().getContentAsString()).get("token").asText();
        tokenOut[0] = t;
        return new long[]{c.get("account").get("id").asLong()};
    }

    @Test
    void listaSoloEventosVendiblesYFuturosConSuCartelera() throws Exception {
        String tag = uid();
        long publicado = rm.event("Copa " + tag, LocalDateTime.now().plusDays(20), "PUBLISHED");
        rm.event("Borrador " + tag, LocalDateTime.now().plusDays(20), "DRAFT");
        rm.event("Pasado " + tag, LocalDateTime.now().minusDays(1), "PUBLISHED");
        rm.event("Cancelado " + tag, LocalDateTime.now().plusDays(5), "CANCELLED");
        long cerrado = rm.event("Cerrado " + tag, LocalDateTime.now().plusDays(25), "CLOSED");
        rm.bout(publicado, rm.boxer("Ana", "Roja"), rm.boxer("Bea", "Azul"), 1);
        rm.bout(publicado, rm.boxer("Ceci", "Roja"), rm.boxer("Dani", "Azul"), 2);

        call(admin, get("/api/admin/ringmatch-events").param("q", tag), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].eventId").value((int) publicado))
                .andExpect(jsonPath("$.content[0].bouts").value(2))
                .andExpect(jsonPath("$.content[0].sales").doesNotExist())
                .andExpect(jsonPath("$.content[1].eventId").value((int) cerrado));
    }

    @Test
    void habilitarVentaYVerlaComoOrganizador() throws Exception {
        String[] t = new String[1];
        long orgId = organizer(t)[0];
        long ev = rm.event("Gala " + uid(), LocalDateTime.now().plusDays(10), "PUBLISHED");

        call(admin, post("/api/admin/event-sales"), Map.of("eventId", ev, "organizerId", orgId, "venueId", venueId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sales.status").value("DRAFT"))
                .andExpect(jsonPath("$.sales.organizerName").value("Olga Ríos"))
                .andExpect(jsonPath("$.sales.venueCapacity").value(500));

        call(admin, post("/api/admin/event-sales"), Map.of("eventId", ev, "organizerId", orgId, "venueId", venueId))
                .andExpect(status().isConflict());

        call(t[0], get("/api/organizer/events"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventId").value((int) ev));
    }

    @Test
    void validaEventoOrganizadorYRecinto() throws Exception {
        String[] t = new String[1];
        long orgId = organizer(t)[0];
        long borrador = rm.event("Borrador " + uid(), LocalDateTime.now().plusDays(10), "DRAFT");
        long pasado = rm.event("Pasado " + uid(), LocalDateTime.now().minusDays(2), "PUBLISHED");
        long ok = rm.event("Ok " + uid(), LocalDateTime.now().plusDays(10), "PUBLISHED");
        long adminId = login("admin@ringpass.local", "Admin123!").get("user").get("id").asLong();

        call(admin, post("/api/admin/event-sales"), Map.of("eventId", 999_999_999L, "organizerId", orgId, "venueId", venueId))
                .andExpect(jsonPath("$.fields.eventId").value("Ese evento no existe en RingMatch."));
        call(admin, post("/api/admin/event-sales"), Map.of("eventId", borrador, "organizerId", orgId, "venueId", venueId))
                .andExpect(jsonPath("$.fields.eventId").value("Solo se pueden vender eventos publicados en RingMatch."));
        call(admin, post("/api/admin/event-sales"), Map.of("eventId", pasado, "organizerId", orgId, "venueId", venueId))
                .andExpect(jsonPath("$.fields.eventId").value("El evento ya pasó."));
        call(admin, post("/api/admin/event-sales"), Map.of("eventId", ok, "organizerId", adminId, "venueId", venueId))
                .andExpect(jsonPath("$.fields.organizerId").value("Elige un organizador válido."));
        call(admin, patch("/api/admin/venues/" + venueId + "/active"), Map.of("active", false));
        call(admin, post("/api/admin/event-sales"), Map.of("eventId", ok, "organizerId", orgId, "venueId", venueId))
                .andExpect(jsonPath("$.fields.venueId").value("Ese recinto está desactivado."));
    }

    @Test
    void reasignarOrganizadorYRecinto() throws Exception {
        String[] ta = new String[1];
        String[] tb = new String[1];
        long a = organizer(ta)[0];
        long b = organizer(tb)[0];
        long ev = rm.event("Reasigna " + uid(), LocalDateTime.now().plusDays(10), "PUBLISHED");
        long salesId = json.readTree(call(admin, post("/api/admin/event-sales"),
                Map.of("eventId", ev, "organizerId", a, "venueId", venueId)).andReturn().getResponse()
                .getContentAsString()).get("sales").get("id").asLong();

        call(admin, put("/api/admin/event-sales/" + salesId), Map.of("organizerId", b, "venueId", venueId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.sales.organizerId").value((int) b));
        call(ta[0], get("/api/organizer/events"), null).andExpect(jsonPath("$.length()").value(0));
        call(tb[0], get("/api/organizer/events"), null).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void unEventoCanceladoEnRingMatchSuspendeSuVenta() throws Exception {
        String[] t = new String[1];
        long orgId = organizer(t)[0];
        long ev = rm.event("Se cancela " + uid(), LocalDateTime.now().plusDays(10), "PUBLISHED");
        long salesId = json.readTree(call(admin, post("/api/admin/event-sales"),
                Map.of("eventId", ev, "organizerId", orgId, "venueId", venueId)).andReturn().getResponse()
                .getContentAsString()).get("sales").get("id").asLong();

        rm.setStatus(ev, "CANCELLED");
        assertThat(service.suspendCancelledEvents()).isGreaterThanOrEqualTo(1);

        call(t[0], get("/api/organizer/events"), null)
                .andExpect(jsonPath("$[0].sales.status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].sales.cancelledAt").exists())
                .andExpect(jsonPath("$[0].ringmatchStatus").value("CANCELLED"));
        call(admin, put("/api/admin/event-sales/" + salesId), Map.of("organizerId", orgId, "venueId", venueId))
                .andExpect(status().isConflict());
        // Una segunda revisión ya no lo cuenta
        assertThat(service.suspendCancelledEvents()).isZero();
    }

    @Test
    void soloAdminYOrganizador() throws Exception {
        String[] t = new String[1];
        organizer(t);
        call(t[0], get("/api/admin/ringmatch-events"), null).andExpect(status().isForbidden());
        call(admin, get("/api/organizer/events"), null).andExpect(status().isForbidden());
    }
}
