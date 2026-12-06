package com.ringpass.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountAdminTest {
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    String admin;

    @BeforeEach
    void loginAdmin() throws Exception {
        admin = login("admin@ringpass.local", "Admin123!").get("token").asText();
    }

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

    Map<String, String> person(String email) {
        return Map.of("firstName", "Olga", "lastName", "Ríos Peña", "email", email, "phone", "7771112233");
    }

    String email(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@ringpass.test";
    }

    /** Crea un organizador y devuelve {token, id} ya con su contraseña definitiva. */
    JsonNode newOrganizer() throws Exception {
        String mail = email("org");
        JsonNode created = json.readTree(call(admin, post("/api/admin/organizers"), person(mail))
                .andReturn().getResponse().getContentAsString());
        JsonNode session = login(mail, created.get("temporaryPassword").asText());
        String token = session.get("token").asText();
        String nuevo = json.readTree(call(token, put("/api/me/password"),
                Map.of("currentPassword", created.get("temporaryPassword").asText(), "newPassword", "Organiza123!"))
                .andReturn().getResponse().getContentAsString()).get("token").asText();
        return json.readTree(json.writeValueAsString(Map.of("token", nuevo, "id", created.get("account").get("id").asLong())));
    }

    @Test
    void elAdminCreaUnOrganizadorConContrasenaTemporal() throws Exception {
        String mail = email("Organizador").toUpperCase();
        String body = call(admin, post("/api/admin/organizers"), person(mail))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.role").value("ORGANIZER"))
                .andExpect(jsonPath("$.account.email").value(mail.toLowerCase()))
                .andExpect(jsonPath("$.account.mustChangePassword").value(true))
                .andExpect(jsonPath("$.temporaryPassword").isString())
                .andReturn().getResponse().getContentAsString();
        String temporal = json.readTree(body).get("temporaryPassword").asText();

        // Entra con la temporal y el backend le pide cambiarla
        JsonNode session = login(mail, temporal);
        org.assertj.core.api.Assertions.assertThat(session.get("user").get("mustChangePassword").asBoolean()).isTrue();

        String token = session.get("token").asText();
        call(token, put("/api/me/password"), Map.of("currentPassword", temporal, "newPassword", "Organiza123!"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(false));
        // La temporal ya no sirve
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", mail, "password", temporal))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void correoDuplicadoYValidaciones() throws Exception {
        String mail = email("dup");
        call(admin, post("/api/admin/organizers"), person(mail)).andExpect(status().isCreated());
        call(admin, post("/api/admin/organizers"), person(mail)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").value("Ya existe una cuenta con ese correo."));
        call(admin, post("/api/admin/organizers"), Map.of("firstName", "", "lastName", "X", "email", "no", "phone", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.firstName").exists())
                .andExpect(jsonPath("$.fields.email").value("Escribe un correo válido"))
                .andExpect(jsonPath("$.fields.phone").exists());
    }

    @Test
    void listaConFiltrosSinExponerContrasenas() throws Exception {
        call(admin, get("/api/admin/users?role=ORGANIZER&size=100"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].role", everyItem(is("ORGANIZER"))))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
        call(admin, get("/api/admin/users").param("q", "admin@ringpass"), null)
                .andExpect(jsonPath("$.content[0].role").value("SUPERADMIN"));
        call(admin, get("/api/admin/users?role=NO_EXISTE"), null).andExpect(status().isBadRequest());
    }

    @Test
    void desactivarCortaElAccesoPeroNoASiMismo() throws Exception {
        JsonNode org = newOrganizer();
        call(org.get("token").asText(), get("/api/me"), null).andExpect(status().isOk());

        call(admin, patch("/api/admin/users/" + org.get("id").asLong() + "/active"), Map.of("active", false))
                .andExpect(jsonPath("$.active").value(false));
        call(org.get("token").asText(), get("/api/me"), null).andExpect(status().isUnauthorized());

        long adminId = login("admin@ringpass.local", "Admin123!").get("user").get("id").asLong();
        call(admin, patch("/api/admin/users/" + adminId + "/active"), Map.of("active", false))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No puedes desactivar tu propia cuenta."));
    }

    @Test
    void cadaOrganizadorAdministraSoloASusTaquilleros() throws Exception {
        JsonNode a = newOrganizer();
        JsonNode b = newOrganizer();
        String ta = a.get("token").asText();
        String tb = b.get("token").asText();

        String body = call(ta, post("/api/organizer/staff"), person(email("taq")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.role").value("STAFF"))
                .andExpect(jsonPath("$.account.organizerName").value("Olga Ríos Peña"))
                .andReturn().getResponse().getContentAsString();
        long staffId = json.readTree(body).get("account").get("id").asLong();
        String temporal = json.readTree(body).get("temporaryPassword").asText();

        call(ta, get("/api/organizer/staff"), null).andExpect(jsonPath("$.totalElements").value(1));
        call(tb, get("/api/organizer/staff"), null).andExpect(jsonPath("$.totalElements").value(0));

        // B no puede tocar al taquillero de A (404, no revela que existe)
        call(tb, patch("/api/organizer/staff/" + staffId + "/active"), Map.of("active", false))
                .andExpect(status().isNotFound());
        call(ta, patch("/api/organizer/staff/" + staffId + "/active"), Map.of("active", false))
                .andExpect(jsonPath("$.active").value(false));

        // El taquillero desactivado no entra
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", json.readTree(body).get("account").get("email").asText(),
                                "password", temporal))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unOrganizadorNoPuedeTocarAUnOrganizadorAunqueAdivineSuId() throws Exception {
        JsonNode a = newOrganizer();
        JsonNode b = newOrganizer();
        call(a.get("token").asText(), patch("/api/organizer/staff/" + b.get("id").asLong() + "/active"),
                Map.of("active", false)).andExpect(status().isNotFound());
        call(a.get("token").asText(), get("/api/admin/users"), null).andExpect(status().isForbidden());
    }
}
