package com.ringpass.web;

import com.ringpass.service.HoldService;
import com.ringpass.support.MutableClock;
import com.ringpass.support.Scenario;
import com.ringpass.support.TestClockConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
class HoldTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired MutableClock clock;
    @Autowired HoldService holdService;
    Scenario sc;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(Instant.now());
        sc = new Scenario(mvc, json, jdbc);
    }

    @Test
    void apartarMuestraDesgloseYDescuentaDisponibilidad() throws Exception {
        long general = sc.eventOnSale(500, new Object[]{"General", "350", 100}).get(0);
        String fan = sc.fan();
        sc.call(fan, post("/api/holds"), Map.of("zoneId", general, "quantity", 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.subtotal").value(700.0))
                .andExpect(jsonPath("$.serviceFee").exists())
                .andExpect(jsonPath("$.secondsLeft").value(org.hamcrest.Matchers.greaterThan(590)));
        mvc.perform(get("/api/events/" + sc.eventId)).andExpect(jsonPath("$.zones[0].available").value(98));
    }

    @Test
    void reglasDeVentaYMaximo() throws Exception {
        long general = sc.eventOnSale(500, new Object[]{"General", "350", 100}).get(0);
        String fan = sc.fan();
        sc.call(fan, post("/api/holds"), Map.of("zoneId", general, "quantity", 7)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Puedes comprar máximo 6 boletos por compra."));
        sc.call(sc.organizer, patch("/api/organizer/events/" + sc.eventId + "/status"), Map.of("action", "PAUSE"));
        sc.call(fan, post("/api/holds"), Map.of("zoneId", general, "quantity", 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("La venta de este evento no está abierta."));
        sc.call(sc.organizer, post("/api/holds"), Map.of("zoneId", general, "quantity", 1)).andExpect(status().isForbidden());
    }

    @Test
    void unApartadoPorEventoYLiberar() throws Exception {
        long general = sc.eventOnSale(10, new Object[]{"General", "100", 4}).get(0);
        String fan = sc.fan();
        sc.hold(fan, general, 3);
        long segundo = sc.hold(fan, general, 4);   // libera el primero, así que sí caben 4
        sc.call(sc.fan(), post("/api/holds"), Map.of("zoneId", general, "quantity", 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya no hay lugares en General. Prueba otra zona."));
        sc.call(fan, delete("/api/holds/" + segundo), null).andExpect(status().isNoContent());
        sc.call(sc.fan(), post("/api/holds"), Map.of("zoneId", general, "quantity", 4)).andExpect(status().isCreated());
    }

    @Test
    void alVencerLosLugaresRegresan() throws Exception {
        long general = sc.eventOnSale(10, new Object[]{"General", "100", 2}).get(0);
        String a = sc.fan();
        long h = sc.hold(a, general, 2);
        sc.call(sc.fan(), post("/api/holds"), Map.of("zoneId", general, "quantity", 1)).andExpect(status().isConflict());

        clock.advance(Duration.ofMinutes(10).plusSeconds(1));
        String b = sc.fan();   // nueva sesión con el reloj adelantado
        sc.call(b, post("/api/holds"), Map.of("zoneId", general, "quantity", 2)).andExpect(status().isCreated());
        assertThat(holdService.expireOld()).isGreaterThanOrEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM holds WHERE id = ?", String.class, h)).isEqualTo("EXPIRED");
    }

    @Test
    void nadieAjenoVeOTocaMiApartado() throws Exception {
        long general = sc.eventOnSale(10, new Object[]{"General", "100", 5}).get(0);
        long h = sc.hold(sc.fan(), general, 1);
        String otro = sc.fan();
        sc.call(otro, get("/api/holds/" + h), null).andExpect(status().isNotFound());
        sc.call(otro, delete("/api/holds/" + h), null).andExpect(status().isNotFound());
    }

    /** 30 aficionados intentan apartar al mismo tiempo una zona de 5 lugares: exactamente 5 lo logran. */
    @Test
    void sinSobreventaConComprasSimultaneas() throws Exception {
        long zona = sc.eventOnSale(100, new Object[]{"Ring side", "900", 5}).get(0);
        List<String> fans = new ArrayList<>();
        for (int i = 0; i < 30; i++) fans.add(sc.fan());

        ExecutorService pool = Executors.newFixedThreadPool(15);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger full = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (String f : fans) {
            futures.add(pool.submit(() -> {
                start.await();
                int code = sc.call(f, post("/api/holds"), Map.of("zoneId", zona, "quantity", 1))
                        .andReturn().getResponse().getStatus();
                if (code == 201) ok.incrementAndGet();
                else if (code == 409) full.incrementAndGet();
                return null;
            }));
        }
        start.countDown();
        for (Future<?> fu : futures) fu.get(60, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(ok.get()).isEqualTo(5);
        assertThat(full.get()).isEqualTo(25);
        Long held = jdbc.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM holds WHERE event_zone_id = ? AND status = 'ACTIVE'",
                Long.class, zona);
        assertThat(held).isEqualTo(5);
    }
}
