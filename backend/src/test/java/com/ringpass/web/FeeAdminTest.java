package com.ringpass.web;

import com.ringpass.support.MutableClock;
import com.ringpass.support.TestClockConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
class FeeAdminTest {
    static final ZoneId MX = ZoneId.of("America/Mexico_City");
    /** Cada prueba programa en días distintos para no chocar con otras configuraciones. */
    static final AtomicInteger DAY = new AtomicInteger(30);

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired MutableClock clock;
    String admin;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(Instant.now());
        login();
    }

    /** El token dura 8 h: tras mover el reloj hay que volver a iniciar sesión. */
    void login() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@ringpass.local\",\"password\":\"Admin123!\"}"))
                .andReturn().getResponse().getContentAsString();
        admin = json.readTree(body).get("token").asText();
    }

    ResultActions call(MockHttpServletRequestBuilder req, Object body) throws Exception {
        req.header("Authorization", "Bearer " + admin);
        if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(req);
    }

    Map<String, Object> config(String pct, String fixed, String don, LocalDateTime from) {
        Map<String, Object> m = new HashMap<>();
        m.put("ticketFeePercent", pct);
        m.put("ticketFeeFixed", fixed);
        m.put("donationFeePercent", don);
        if (from != null) m.put("validFrom", from.toString());
        return m;
    }

    LocalDateTime nowMx() {
        return LocalDateTime.ofInstant(clock.instant(), MX).truncatedTo(ChronoUnit.MINUTES);
    }

    @Test
    void hayUnaConfiguracionVigenteDesdeElInicio() throws Exception {
        call(get("/api/admin/fees"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.current.status").value("CURRENT"))
                .andExpect(jsonPath("$.current.ticketFeePercent").exists())
                .andExpect(jsonPath("$.history.length()").isNumber());
    }

    @Test
    void unaProgramadaEntraEnVigorCuandoLlegaSuFecha() throws Exception {
        LocalDateTime start = nowMx().plusDays(DAY.incrementAndGet());
        String body = call(post("/api/admin/fees"), config("12.5", "15", "3", start))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.ticketFeePercent").value(12.5))
                .andExpect(jsonPath("$.createdBy").value("Super Admin"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).get("id").asLong();

        call(get("/api/admin/fees"), null).andExpect(jsonPath("$.current.id").value(org.hamcrest.Matchers.not((int) id)));

        clock.set(start.plusMinutes(1).atZone(MX).toInstant());
        login();
        call(get("/api/admin/fees"), null)
                .andExpect(jsonPath("$.current.id").value((int) id))
                .andExpect(jsonPath("$.current.donationFeePercent").value(3.0));
    }

    @Test
    void sinFechaAplicaDesdeAhora() throws Exception {
        // Se mueve el reloj a un día libre para no chocar con otra configuración "desde ahora".
        clock.advance(Duration.ofDays(DAY.incrementAndGet() + 500L));
        login();
        call(post("/api/admin/fees"), config("9", "0", "0", null))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CURRENT"));
        call(get("/api/admin/fees"), null).andExpect(jsonPath("$.current.ticketFeePercent").value(9.0));
    }

    @Test
    void noSePuedeProgramarEnElPasadoNiRepetirFecha() throws Exception {
        call(post("/api/admin/fees"), config("8", "10", "0", nowMx().minusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.validFrom").value("La fecha de inicio no puede estar en el pasado."));

        LocalDateTime start = nowMx().plusDays(DAY.incrementAndGet());
        call(post("/api/admin/fees"), config("8", "10", "0", start)).andExpect(status().isCreated());
        call(post("/api/admin/fees"), config("9", "10", "0", start)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.validFrom").value("Ya hay una configuración que empieza en ese momento."));
    }

    @Test
    void limitesYDecimales() throws Exception {
        LocalDateTime start = nowMx().plusDays(DAY.incrementAndGet());
        call(post("/api/admin/fees"), config("31", "-1", "20.5", start)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.ticketFeePercent").value("El máximo es 30 %"))
                .andExpect(jsonPath("$.fields.ticketFeeFixed").value("No puede ser negativo"))
                .andExpect(jsonPath("$.fields.donationFeePercent").value("El máximo es 20 %"));
        call(post("/api/admin/fees"), config("8.125", "10", "0", start)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.ticketFeePercent").value("Usa hasta 2 decimales"));
    }

    @Test
    void soloSeBorranLasProgramadas() throws Exception {
        LocalDateTime start = nowMx().plusDays(DAY.incrementAndGet());
        long id = json.readTree(call(post("/api/admin/fees"), config("10", "5", "1", start))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        long vigente = json.readTree(call(get("/api/admin/fees"), null).andReturn().getResponse()
                .getContentAsString()).get("current").get("id").asLong();

        call(delete("/api/admin/fees/" + vigente), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Solo se pueden eliminar configuraciones programadas que aún no empiezan."));
        call(delete("/api/admin/fees/" + id), null).andExpect(status().isNoContent());
        call(delete("/api/admin/fees/" + id), null).andExpect(status().isNotFound());
    }
}
