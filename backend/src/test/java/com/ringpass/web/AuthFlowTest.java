package com.ringpass.web;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.ringpass.model.Role;
import com.ringpass.model.User;
import com.ringpass.repository.UserRepository;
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

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
class AuthFlowTest {
    static final String PASS = "Segura123!";

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired UserRepository users;
    @Autowired MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.set(Instant.now());
    }

    String newEmail() {
        return "fan-" + UUID.randomUUID() + "@correo.mx";
    }

    ResultActions register(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("firstName", "Ana", "lastName", "López Pérez",
                        "email", email, "phone", "7771234567", "password", password))));
    }

    ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }

    String token(ResultActions r) throws Exception {
        JsonNode body = json.readTree(r.andReturn().getResponse().getContentAsString());
        return body.get("token").asText();
    }

    @Test
    void registroCreaAficionadoYDejaLaSesionIniciada() throws Exception {
        String email = newEmail();
        String t = token(register(email.toUpperCase(), PASS)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.expiresAt").exists()));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ana López Pérez"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User u = users.findByEmail(email).orElseThrow();
        assertThat(u.getPasswordHash()).startsWith("$2").isNotEqualTo(PASS);
    }

    @Test
    void registroRechazaCorreoDuplicado() throws Exception {
        String email = newEmail();
        register(email, PASS).andExpect(status().isCreated());
        register(email, PASS).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe una cuenta con ese correo."));
    }

    @Test
    void registroValidaLosCamposEnEspanol() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("firstName", "A1", "lastName", "",
                                "email", "no-es-correo", "phone", "123", "password", "debil"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.firstName").exists())
                .andExpect(jsonPath("$.fields.lastName").exists())
                .andExpect(jsonPath("$.fields.email").value("Escribe un correo válido"))
                .andExpect(jsonPath("$.fields.phone").value("El teléfono debe tener 10 dígitos"))
                .andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void contrasenaSinSimboloNoSeAcepta() throws Exception {
        register(newEmail(), "Segura1234").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void loginCorrectoEIncorrecto() throws Exception {
        String email = newEmail();
        register(email, PASS);
        login(email, PASS).andExpect(status().isOk()).andExpect(jsonPath("$.token").exists());
        login(email, "Otra123!").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos."));
        // Mismo mensaje si el correo no existe: no se revela qué cuentas hay
        login(newEmail(), PASS).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos."));
    }

    @Test
    void cincoIntentosFallidosBloqueanQuinceMinutos() throws Exception {
        String email = newEmail();
        register(email, PASS);
        for (int i = 0; i < 5; i++) login(email, "Mala123!").andExpect(status().isUnauthorized());

        // Bloqueado aunque ahora la contraseña sea correcta
        login(email, PASS).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value("Demasiados intentos fallidos. Intenta de nuevo en 15 minutos."));

        clock.advance(Duration.ofMinutes(14));
        login(email, PASS).andExpect(status().isTooManyRequests());

        clock.advance(Duration.ofMinutes(1).plusSeconds(1));
        login(email, PASS).andExpect(status().isOk());
    }

    @Test
    void unLoginCorrectoReiniciaElContador() throws Exception {
        String email = newEmail();
        register(email, PASS);
        for (int i = 0; i < 4; i++) login(email, "Mala123!");
        login(email, PASS).andExpect(status().isOk());
        for (int i = 0; i < 4; i++) login(email, "Mala123!");
        login(email, PASS).andExpect(status().isOk());
    }

    @Test
    void cuentaDesactivadaNoEntraYPierdeSuSesion() throws Exception {
        String email = newEmail();
        String t = token(register(email, PASS));
        User u = users.findByEmail(email).orElseThrow();
        u.setActive(false);
        users.save(u);

        login(email, PASS).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Tu cuenta está desactivada. Contacta al administrador."));
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + t)).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenAlteradoOVencidoNoSirve() throws Exception {
        String t = token(register(newEmail(), PASS));
        String alterado = t.substring(0, t.length() - 3) + (t.endsWith("AAA") ? "BBB" : "AAA");
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + alterado)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer basura")).andExpect(status().isUnauthorized());

        clock.advance(Duration.ofHours(8).plusMinutes(1));
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + t)).andExpect(status().isUnauthorized());
    }

    @Test
    void elSuperAdminSembradoPuedeEntrar() throws Exception {
        login("admin@ringpass.local", "Admin123!").andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value(Role.SUPERADMIN.name()));
    }
}
