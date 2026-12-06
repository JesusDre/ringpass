package com.ringpass.web;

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
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogAdminTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    String admin;

    @BeforeEach
    void loginAdmin() throws Exception {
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

    long idOf(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    Map<String, Object> venue(String name, String city) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("address", "Av. Morelos 100, Centro");
        m.put("city", city);
        m.put("state", "Morelos");
        m.put("maxCapacity", 800);
        return m;
    }

    @Test
    void crudCompletoDeRecintos() throws Exception {
        String name = "Arena " + UUID.randomUUID().toString().substring(0, 8);
        long id = idOf(call(post("/api/admin/venues"), venue(name, "Cuernavaca"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true)));

        call(get("/api/admin/venues/" + id), null).andExpect(jsonPath("$.name").value(name));

        Map<String, Object> cambio = venue(name, "Cuernavaca");
        cambio.put("maxCapacity", 1200);
        call(put("/api/admin/venues/" + id), cambio).andExpect(status().isOk())
                .andExpect(jsonPath("$.maxCapacity").value(1200));

        call(patch("/api/admin/venues/" + id + "/active"), Map.of("active", false))
                .andExpect(jsonPath("$.active").value(false));
        call(get("/api/admin/venues?active=true&size=100"), null)
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) id))));

        call(delete("/api/admin/venues/" + id), null).andExpect(status().isNoContent());
        call(get("/api/admin/venues/" + id), null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recinto no encontrado."));
    }

    @Test
    void recintoDuplicadoEnLaMismaCiudadSeMarcaEnElNombre() throws Exception {
        String name = "Gimnasio " + UUID.randomUUID().toString().substring(0, 8);
        call(post("/api/admin/venues"), venue(name, "Jiutepec")).andExpect(status().isCreated());
        call(post("/api/admin/venues"), venue(name.toUpperCase(), "jiutepec")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").value("Ya existe un recinto con ese nombre en esa ciudad."));
        // Mismo nombre en otra ciudad sí se permite
        call(post("/api/admin/venues"), venue(name, "Cuautla")).andExpect(status().isCreated());
    }

    @Test
    void recintoValidaCampos() throws Exception {
        Map<String, Object> malo = venue("", "");
        malo.put("maxCapacity", 0);
        call(post("/api/admin/venues"), malo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").value("Escribe el nombre del recinto"))
                .andExpect(jsonPath("$.fields.city").exists())
                .andExpect(jsonPath("$.fields.maxCapacity").value("El aforo debe ser al menos 1"));
    }

    @Test
    void busquedaYPaginacion() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6);
        for (int i = 1; i <= 3; i++) call(post("/api/admin/venues"), venue("Busca " + tag + " " + i, "Temixco"));
        call(get("/api/admin/venues?q=" + tag + "&size=2&page=0"), null)
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));
        call(get("/api/admin/venues?q=" + tag + "&size=2&page=1"), null)
                .andExpect(jsonPath("$.content.length()").value(1));
        // Los comodines del usuario no se interpretan
        call(get("/api/admin/venues").param("q", "%_%" + tag + "%"), null).andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void tiposDeZonaSembradosYOrdenados() throws Exception {
        call(get("/api/admin/zone-types?size=50"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Ring side"))
                .andExpect(jsonPath("$.content[0].sortOrder").value(1));

        String name = "Palco " + UUID.randomUUID().toString().substring(0, 6);
        long id = idOf(call(post("/api/admin/zone-types"),
                Map.of("name", name, "description", "  ", "sortOrder", 4)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").doesNotExist()));
        call(post("/api/admin/zone-types"), Map.of("name", name.toLowerCase(), "sortOrder", 5))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").value("Ya existe un tipo de zona con ese nombre."));
        call(put("/api/admin/zone-types/" + id), Map.of("name", name, "sortOrder", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.sortOrder").value("El orden empieza en 1"));
    }

    @Test
    void metodosDePagoElCodigoNoCambia() throws Exception {
        call(get("/api/admin/payment-methods?q=sandbox"), null)
                .andExpect(jsonPath("$.content[0].code").value("CARD_SANDBOX"));

        String code = "VALE_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase().replace('-', '_');
        long id = idOf(call(post("/api/admin/payment-methods"),
                Map.of("code", code, "name", "Vale " + code)).andExpect(status().isCreated()));

        call(post("/api/admin/payment-methods"), Map.of("code", code, "name", "Otro nombre " + code))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.code").value("Ya existe un método de pago con ese código."));
        call(post("/api/admin/payment-methods"), Map.of("code", "minusculas", "name", "X"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.code").exists());
        call(post("/api/admin/payment-methods"), Map.of("name", "Sin código " + code))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.code").value("Escribe el código"));

        call(put("/api/admin/payment-methods/" + id), Map.of("code", "OTRO_CODIGO", "name", "Vale renombrado " + code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.name").value("Vale renombrado " + code));
    }

    @Test
    void noSeBorraLoQueEstaEnUso() throws Exception {
        // Simula una tabla futura que referencia al método de pago (como lo harán los pagos en #17)
        jdbc.execute("CREATE TABLE IF NOT EXISTS prueba_uso (id BIGINT PRIMARY KEY, pm BIGINT, "
                + "FOREIGN KEY (pm) REFERENCES payment_methods(id))");
        String code = "USO_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase().replace('-', '_');
        long id = idOf(call(post("/api/admin/payment-methods"), Map.of("code", code, "name", "En uso " + code)));
        jdbc.update("INSERT INTO prueba_uso (id, pm) VALUES (?, ?)", id, id);

        call(delete("/api/admin/payment-methods/" + id), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No se puede eliminar porque ya está en uso. Desactívalo en su lugar."));
        call(patch("/api/admin/payment-methods/" + id + "/active"), Map.of("active", false))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void soloElSuperAdmin() throws Exception {
        String fan = json.readTree(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("firstName", "Fan", "lastName", "Curioso",
                        "email", "curioso-" + UUID.randomUUID() + "@correo.mx", "phone", "5500000000",
                        "password", "Segura123!")))).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/admin/venues").header("Authorization", "Bearer " + fan)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/zone-types").header("Authorization", "Bearer " + fan)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"sortOrder\":1}"))
                .andExpect(status().isForbidden());
    }
}
