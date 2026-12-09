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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Catálogo público: se consulta SIN sesión. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicEventsTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    RingMatchFixture rm;
    String admin;
    long organizerId;

    static String uid() { return UUID.randomUUID().toString().substring(0, 8); }

    @BeforeEach
    void setUp() throws Exception {
        rm = new RingMatchFixture(jdbc);
        admin = json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@ringpass.local\",\"password\":\"Admin123!\"}"))
                .andReturn().getResponse().getContentAsString()).get("token").asText();
        organizerId = json.readTree(call(post("/api/admin/organizers"), Map.of("firstName", "Olga", "lastName", "Ríos",
                "email", "org-" + uid() + "@ringpass.test", "phone", "7771112233")).andReturn().getResponse()
                .getContentAsString()).get("account").get("id").asLong();
    }

    ResultActions call(MockHttpServletRequestBuilder req, Object body) throws Exception {
        req.header("Authorization", "Bearer " + admin);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req);
    }

    long venue(String name, String city, String state) throws Exception {
        return json.readTree(call(post("/api/admin/venues"), Map.of("name", name, "address", "Centro", "city", city,
                "state", state, "maxCapacity", 1000)).andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    /** Evento de RingMatch con venta habilitada; devuelve el id de la venta. */
    long sales(long eventId, long venueId, String status) throws Exception {
        JsonNode r = json.readTree(call(post("/api/admin/event-sales"),
                Map.of("eventId", eventId, "organizerId", organizerId, "venueId", venueId))
                .andReturn().getResponse().getContentAsString());
        long id = r.get("sales").get("id").asLong();
        jdbc.update("UPDATE event_sales SET sales_status = ? WHERE id = ?", status, id);
        return id;
    }

    void zone(long salesId, String type, String price, int capacity, int sold) {
        Long typeId = jdbc.queryForObject("SELECT id FROM zone_types WHERE name = ?", Long.class, type);
        jdbc.update("INSERT INTO event_zones (event_sales_id, zone_type_id, price, capacity, sold, created_at, updated_at) "
                + "VALUES (?,?,?,?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", salesId, typeId, new java.math.BigDecimal(price),
                capacity, sold);
    }

    @Test
    void catalogoSinSesionSoloConVentaAbiertaOPausada() throws Exception {
        String tag = uid();
        long v = venue("Arena " + tag, "Cuernavaca", "Morelos");
        long aVenta = rm.event("A la venta " + tag, LocalDateTime.now().plusDays(10), "PUBLISHED");
        long pausada = rm.event("Pausada " + tag, LocalDateTime.now().plusDays(12), "PUBLISHED");
        long borrador = rm.event("Borrador " + tag, LocalDateTime.now().plusDays(8), "PUBLISHED");
        long s1 = sales(aVenta, v, "ON_SALE");
        zone(s1, "General", "250.00", 500, 100);
        zone(s1, "Ring side", "900.00", 50, 0);
        sales(pausada, v, "PAUSED");
        sales(borrador, v, "DRAFT");
        rm.bout(aVenta, rm.boxer("Ana", "Roja"), rm.boxer("Bea", "Azul"), 1);

        mvc.perform(get("/api/events").param("q", tag)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].eventId").value((int) aVenta))
                .andExpect(jsonPath("$.content[0].minPrice").value(250.0))
                .andExpect(jsonPath("$.content[0].available").value(450))
                .andExpect(jsonPath("$.content[0].bouts").value(1))
                .andExpect(jsonPath("$.content[0].venueName").value("Arena " + tag))
                .andExpect(jsonPath("$.content[0].organizerName").doesNotExist())
                .andExpect(jsonPath("$.content[1].salesStatus").value("PAUSED"));
    }

    @Test
    void filtrosPorEstadoYFecha() throws Exception {
        String tag = uid();
        long mor = venue("Mor " + tag, "Cuautla", "Morelos");
        long gro = venue("Gro " + tag, "Acapulco", "Guerrero");
        long cerca = rm.event("Cerca " + tag, LocalDateTime.now().plusDays(3), "PUBLISHED");
        long lejos = rm.event("Lejos " + tag, LocalDateTime.now().plusDays(60), "PUBLISHED");
        sales(cerca, mor, "ON_SALE");
        sales(lejos, gro, "ON_SALE");

        mvc.perform(get("/api/events").param("q", tag).param("state", "Guerrero"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].eventId").value((int) lejos));
        mvc.perform(get("/api/events").param("q", tag).param("to", LocalDate.now().plusDays(30).toString()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].eventId").value((int) cerca));
        mvc.perform(get("/api/events").param("q", tag).param("from", LocalDate.now().plusDays(30).toString()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].eventId").value((int) lejos));
        mvc.perform(get("/api/events/states"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@ == 'Guerrero')]").exists());
    }

    @Test
    void detalleConZonasOrdenadasYCartelera() throws Exception {
        String tag = uid();
        long v = venue("Detalle " + tag, "Jiutepec", "Morelos");
        long ev = rm.event("Gala " + tag, LocalDateTime.now().plusDays(15), "PUBLISHED");
        long s = sales(ev, v, "ON_SALE");
        zone(s, "General", "200.00", 400, 395);    // quedan 5 de 400 -> pocos
        zone(s, "Ring side", "800.00", 20, 20);     // agotada
        zone(s, "Preferente", "450.00", 100, 10);
        rm.bout(ev, rm.boxer("Luis", "Hernández"), rm.boxer("Diego", "Ramírez"), 2);
        rm.bout(ev, rm.boxer("Vale", "Torres"), rm.boxer("Sofi", "Navarro"), 1);

        mvc.perform(get("/api/events/" + ev)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Gala " + tag))
                .andExpect(jsonPath("$.venue.city").value("Jiutepec"))
                .andExpect(jsonPath("$.zones[0].name").value("Ring side"))
                .andExpect(jsonPath("$.zones[0].soldOut").value(true))
                .andExpect(jsonPath("$.zones[1].name").value("Preferente"))
                .andExpect(jsonPath("$.zones[1].lowStock").value(false))
                .andExpect(jsonPath("$.zones[2].name").value("General"))
                .andExpect(jsonPath("$.zones[2].available").value(5))
                .andExpect(jsonPath("$.zones[2].lowStock").value(true))
                .andExpect(jsonPath("$.card[0].order").value(1))
                .andExpect(jsonPath("$.card[0].red.name").value("Vale Torres"))
                .andExpect(jsonPath("$.card[0].blue.gym").value("Gimnasio Zapata"))
                .andExpect(jsonPath("$.card[1].red.name").value("Luis Hernández"));
    }

    @Test
    void borradoresYEventosAjenosNoSeVen() throws Exception {
        String tag = uid();
        long v = venue("Oculto " + tag, "Temixco", "Morelos");
        long borrador = rm.event("Borrador " + tag, LocalDateTime.now().plusDays(5), "PUBLISHED");
        long cancelado = rm.event("Cancelado " + tag, LocalDateTime.now().plusDays(5), "PUBLISHED");
        long sinVenta = rm.event("Sin venta " + tag, LocalDateTime.now().plusDays(5), "PUBLISHED");
        sales(borrador, v, "DRAFT");
        sales(cancelado, v, "CANCELLED");

        mvc.perform(get("/api/events/" + borrador)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Evento no encontrado."));
        mvc.perform(get("/api/events/" + sinVenta)).andExpect(status().isNotFound());
        // Con el enlace, un cancelado se puede abrir para avisar al público
        mvc.perform(get("/api/events/" + cancelado)).andExpect(status().isOk())
                .andExpect(jsonPath("$.salesStatus").value("CANCELLED"));
        mvc.perform(get("/api/events").param("q", tag)).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void elCatalogoNoAbreEscrituras() throws Exception {
        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/events/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
