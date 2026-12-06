package com.ringpass.web;

import com.ringpass.support.TestClockConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
class ProfileFlowTest {
    static final String PASS = "Segura123!";
    static final String NEW_PASS = "Nueva456#";

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;

    record Session(String email, String token) {}

    Session newFan() throws Exception {
        String email = "perfil-" + UUID.randomUUID() + "@correo.mx";
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("firstName", "Luis", "lastName", "Mora",
                                "email", email, "phone", "5512345678", "password", PASS))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Session(email, json.readTree(body).get("token").asText());
    }

    ResultActions putJson(String url, String token, Object body) throws Exception {
        var req = put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }

    @Test
    void editaNombreYTelefonoPeroNoElCorreo() throws Exception {
        Session s = newFan();
        putJson("/api/me", s.token(), Map.of("firstName", "José Luis", "lastName", "Mora Díaz",
                "phone", "7779876543", "email", "otro@correo.mx"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("José Luis Mora Díaz"))
                .andExpect(jsonPath("$.phone").value("7779876543"))
                .andExpect(jsonPath("$.email").value(s.email()));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + s.token()))
                .andExpect(jsonPath("$.firstName").value("José Luis"));
    }

    @Test
    void perfilValidaCampos() throws Exception {
        Session s = newFan();
        putJson("/api/me", s.token(), Map.of("firstName", "", "lastName", "M", "phone", "12ab"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.firstName").exists())
                .andExpect(jsonPath("$.fields.lastName").exists())
                .andExpect(jsonPath("$.fields.phone").value("El teléfono debe tener 10 dígitos"));
    }

    @Test
    void perfilRequiereSesion() throws Exception {
        putJson("/api/me", null, Map.of("firstName", "A", "lastName", "B", "phone", "1234567890"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void contrasenaActualIncorrectaSeMarcaEnSuCampo() throws Exception {
        Session s = newFan();
        putJson("/api/me/password", s.token(), Map.of("currentPassword", "NoEs123!", "newPassword", NEW_PASS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.currentPassword").value("La contraseña actual no es correcta."));
    }

    @Test
    void nuevaContrasenaDebeSerSeguraYDistinta() throws Exception {
        Session s = newFan();
        putJson("/api/me/password", s.token(), Map.of("currentPassword", PASS, "newPassword", "debil"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.newPassword").exists());
        putJson("/api/me/password", s.token(), Map.of("currentPassword", PASS, "newPassword", PASS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.newPassword").value("La nueva contraseña debe ser distinta a la actual."));
    }

    @Test
    void cambiarContrasenaCierraLasDemasSesiones() throws Exception {
        Session s = newFan();
        String otroDispositivo = json.readTree(login(s.email(), PASS).andReturn().getResponse()
                .getContentAsString()).get("token").asText();

        String body = putJson("/api/me/password", s.token(),
                Map.of("currentPassword", PASS, "newPassword", NEW_PASS))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").exists())
                .andReturn().getResponse().getContentAsString();
        String nuevo = json.readTree(body).get("token").asText();

        // Los tokens anteriores ya no sirven; el nuevo sí.
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + s.token())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + otroDispositivo)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + nuevo)).andExpect(status().isOk());

        login(s.email(), PASS).andExpect(status().isUnauthorized());
        login(s.email(), NEW_PASS).andExpect(status().isOk());
    }

    @Test
    void cincoIntentosConLaActualIncorrectaBloquean() throws Exception {
        Session s = newFan();
        for (int i = 0; i < 5; i++) {
            putJson("/api/me/password", s.token(), Map.of("currentPassword", "Mala123!", "newPassword", NEW_PASS))
                    .andExpect(status().isBadRequest());
        }
        putJson("/api/me/password", s.token(), Map.of("currentPassword", PASS, "newPassword", NEW_PASS))
                .andExpect(status().isTooManyRequests());
    }
}
