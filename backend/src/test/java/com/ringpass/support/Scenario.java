package com.ringpass.support;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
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

/**
 * Arma escenarios completos para las pruebas de compra: SuperAdmin, organizador, recinto,
 * evento de RingMatch con venta abierta y zonas, y aficionados.
 */
public class Scenario {
    public static final String FAN_PASS = "Segura123!";
    private final MockMvc mvc;
    private final JsonMapper json;
    private final JdbcTemplate jdbc;
    public final RingMatchFixture rm;
    public final String admin;

    public String organizer;
    public long organizerId;
    public long eventId;
    public LocalDateTime eventDate;

    public Scenario(MockMvc mvc, JsonMapper json, JdbcTemplate jdbc) throws Exception {
        this.mvc = mvc;
        this.json = json;
        this.jdbc = jdbc;
        this.rm = new RingMatchFixture(jdbc);
        this.admin = login("admin@ringpass.local", "Admin123!");
    }

    public static String uid() { return UUID.randomUUID().toString().substring(0, 8); }

    public JsonNode body(ResultActions r) throws Exception {
        String s = r.andReturn().getResponse().getContentAsString();
        return s.isEmpty() ? null : json.readTree(s);
    }

    public ResultActions call(String token, MockHttpServletRequestBuilder req, Object b) throws Exception {
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (b != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(b));
        return mvc.perform(req);
    }

    public String login(String email, String pass) throws Exception {
        return body(call(null, post("/api/auth/login"), Map.of("email", email, "password", pass))).get("token").asText();
    }

    /** Aficionado nuevo con sesión; devuelve su token. */
    public String fan() throws Exception {
        String mail = "fan-" + uid() + "@correo.mx";
        return body(call(null, post("/api/auth/register"), Map.of("firstName", "Fan", "lastName", "De Prueba",
                "email", mail, "phone", "5512345678", "password", FAN_PASS))).get("token").asText();
    }

    /** Evento a la venta con las zonas dadas (nombre de tipo → [precio, aforo]); devuelve ids de zona en orden. */
    public List<Long> eventOnSale(int venueCapacity, Object[]... zones) throws Exception {
        String mail = "org-" + uid() + "@ringpass.test";
        JsonNode c = body(call(admin, post("/api/admin/organizers"),
                Map.of("firstName", "Olga", "lastName", "Ríos", "email", mail, "phone", "7771112233")));
        String temp = c.get("temporaryPassword").asText();
        organizer = body(call(login(mail, temp), put("/api/me/password"),
                Map.of("currentPassword", temp, "newPassword", "Organiza123!"))).get("token").asText();
        organizerId = c.get("account").get("id").asLong();
        long venue = body(call(admin, post("/api/admin/venues"), Map.of("name", "Arena " + uid(), "address", "Centro",
                "city", "Cuernavaca", "state", "Morelos", "maxCapacity", venueCapacity))).get("id").asLong();
        eventDate = LocalDateTime.now().plusDays(20).truncatedTo(ChronoUnit.MINUTES);
        eventId = rm.event("Copa " + uid(), eventDate, "PUBLISHED");
        call(admin, post("/api/admin/event-sales"), Map.of("eventId", eventId, "organizerId", organizerId, "venueId", venue));

        List<Map<String, Object>> zs = new java.util.ArrayList<>();
        for (Object[] z : zones) {
            Long type = jdbc.queryForObject("SELECT id FROM zone_types WHERE name = ?", Long.class, z[0]);
            zs.add(Map.of("zoneTypeId", type, "price", z[1], "capacity", z[2]));
        }
        String base = "/api/organizer/events/" + eventId;
        call(organizer, put(base + "/zones"), Map.of("zones", zs));
        call(organizer, put(base + "/settings"), Map.of("salesEnd", eventDate.minusHours(1).toString(), "maxPerOrder", 6));
        call(organizer, patch(base + "/status"), Map.of("action", "PUBLISH"));
        JsonNode cfg = body(call(organizer, get(base + "/sales"), null));
        List<Long> ids = new java.util.ArrayList<>();
        for (Object[] z : zones) {
            for (JsonNode n : cfg.get("zones")) if (n.get("name").asText().equals(z[0])) ids.add(n.get("id").asLong());
        }
        return ids;
    }

    /** Aparta y devuelve el id del apartado. */
    public long hold(String fan, long zoneId, int qty) throws Exception {
        return body(call(fan, post("/api/holds"), Map.of("zoneId", zoneId, "quantity", qty))).get("id").asLong();
    }

    /** Taquillero del organizador actual, asignado (o no) al evento; devuelve su token. */
    public String staff(boolean assign) throws Exception {
        String mail = "taq-" + uid() + "@ringpass.test";
        JsonNode c = body(call(organizer, post("/api/organizer/staff"),
                Map.of("firstName", "Tomás", "lastName", "García", "email", mail, "phone", "7770000000")));
        String temp = c.get("temporaryPassword").asText();
        String t = body(call(login(mail, temp), put("/api/me/password"),
                Map.of("currentPassword", temp, "newPassword", "Taquilla123!"))).get("token").asText();
        if (assign) {
            call(organizer, put("/api/organizer/events/" + eventId + "/staff"),
                    Map.of("staffIds", List.of(c.get("account").get("id").asLong())));
        }
        return t;
    }

    /** Compra boletos pagando por transferencia simulada y devuelve sus QR. */
    public List<String> buy(String fan, long zoneId, int qty) throws Exception {
        long hold = hold(fan, zoneId, qty);
        JsonNode order = body(call(fan, post("/api/holds/" + hold + "/checkout"),
                Map.of("paymentMethod", "TRANSFER_SIM", "idempotencyKey", UUID.randomUUID().toString())));
        List<String> qrs = new java.util.ArrayList<>();
        for (JsonNode t : body(call(fan, get("/api/tickets/mine"), null))) {
            if (t.get("orderId").asLong() == order.get("id").asLong()) qrs.add(t.get("qr").asText());
        }
        return qrs;
    }
}
