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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DonationTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    Scenario sc;
    long red, blue;

    @BeforeEach
    void setUp() throws Exception {
        sc = new Scenario(mvc, json, jdbc);
        sc.eventOnSale(500, new Object[]{"General", "300", 100});
        red = sc.rm.boxer("Luis", "Hernández");
        blue = sc.rm.boxer("Diego", "Ramírez");
        sc.rm.bout(sc.eventId, red, blue, 1);
    }

    Map<String, Object> donation(long boxer, String amount, String message, boolean anonymous) {
        Map<String, Object> m = new HashMap<>();
        m.put("eventId", sc.eventId);
        m.put("boxerId", boxer);
        m.put("amount", amount);
        if (message != null) m.put("message", message);
        m.put("anonymous", anonymous);
        m.put("paymentMethod", "TRANSFER_SIM");
        m.put("idempotencyKey", UUID.randomUUID().toString());
        return m;
    }

    @Test
    void donarYVerElResumenPublico() throws Exception {
        String a = sc.fan();
        String b = sc.fan();
        sc.call(a, post("/api/donations"), donation(red, "100", "¡Vamos Luis!", false)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.boxerName").value("Luis Hernández"))
                .andExpect(jsonPath("$.platformFee").value(0.0))
                .andExpect(jsonPath("$.netAmount").value(100.0));
        sc.call(b, post("/api/donations"), donation(red, "250.50", "Ánimo", true)).andExpect(status().isCreated());
        sc.call(a, post("/api/donations"), donation(blue, "50", null, false)).andExpect(status().isCreated());

        mvc.perform(get("/api/events/" + sc.eventId + "/donations")).andExpect(status().isOk())
                .andExpect(jsonPath("$.fighters[?(@.boxerId == " + red + ")].total").value(hasItem(350.5)))
                .andExpect(jsonPath("$.fighters[?(@.boxerId == " + red + ")].donors").value(hasItem(2)))
                .andExpect(jsonPath("$.messages[0].donor").value("Anónimo"))
                .andExpect(jsonPath("$.messages[1].donor").value("Fan D."))
                .andExpect(jsonPath("$.messages.length()").value(2));
        sc.call(a, get("/api/donations/mine"), null).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void reglas() throws Exception {
        String fan = sc.fan();
        sc.call(fan, post("/api/donations"), donation(red, "19.99", null, false)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").value("La donación mínima es de $20"));
        sc.call(fan, post("/api/donations"), donation(red, "10000.01", null, false))
                .andExpect(jsonPath("$.fields.amount").value("La donación máxima es de $10,000"));
        long ajeno = sc.rm.boxer("No", "Pelea");
        sc.call(fan, post("/api/donations"), donation(ajeno, "100", null, false))
                .andExpect(jsonPath("$.fields.boxerId").value("Ese peleador no está en la cartelera de este evento."));
        sc.call(fan, post("/api/donations"), donation(red, "100", "x".repeat(201), false))
                .andExpect(jsonPath("$.fields.message").value("Máximo 200 caracteres"));
        jdbc.update("UPDATE event_sales SET sales_status = 'CANCELLED' WHERE event_id = ?", sc.eventId);
        sc.call(fan, post("/api/donations"), donation(red, "100", null, false))
                .andExpect(jsonPath("$.fields.eventId").value("Este evento no recibe donaciones."));
    }

    @Test
    void comisionSaldosYLiquidaciones() throws Exception {
        // Comisión de 5 % sobre donaciones a partir de ahora
        sc.call(sc.admin, post("/api/admin/fees"), Map.of("ticketFeePercent", "8", "ticketFeeFixed", "10",
                "donationFeePercent", "5")).andExpect(status().isCreated());
        String fan = sc.fan();
        sc.call(fan, post("/api/donations"), donation(red, "200", null, false))
                .andExpect(jsonPath("$.platformFee").value(10.0)).andExpect(jsonPath("$.netAmount").value(190.0));

        sc.call(sc.admin, get("/api/admin/fighters/balances"), null)
                .andExpect(jsonPath("$[?(@.boxerId == " + red + ")].pending").value(hasItem(190.0)));
        sc.call(sc.admin, post("/api/admin/payouts"), Map.of("boxerId", red, "amount", "200", "reference", "SPEI 1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").value("El monto supera el saldo pendiente ($190.00)."));
        sc.call(sc.admin, post("/api/admin/payouts"), Map.of("boxerId", red, "amount", "150", "reference", "SPEI 123"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.registeredBy").value("Super Admin"));
        sc.call(sc.admin, get("/api/admin/fighters/balances"), null)
                .andExpect(jsonPath("$[?(@.boxerId == " + red + ")].paidOut").value(hasItem(150.0)))
                .andExpect(jsonPath("$[?(@.boxerId == " + red + ")].pending").value(hasItem(40.0)));
        sc.call(sc.admin, get("/api/admin/payouts"), null).andExpect(jsonPath("$[0].reference").value("SPEI 123"));
        // Regresa la comisión a 0 % para no afectar otras pruebas. "Desde ahora" se guarda al segundo y
        // no puede haber dos configuraciones en el mismo instante: se espera a que cambie el segundo.
        Thread.sleep(1100);
        sc.call(sc.admin, post("/api/admin/fees"), Map.of("ticketFeePercent", "8", "ticketFeeFixed", "10",
                "donationFeePercent", "0")).andExpect(status().isCreated());
    }

    @Test
    void permisos() throws Exception {
        sc.call(sc.organizer, post("/api/donations"), donation(red, "100", null, false)).andExpect(status().isForbidden());
        sc.call(sc.fan(), get("/api/admin/fighters/balances"), null).andExpect(status().isForbidden());
    }
}
